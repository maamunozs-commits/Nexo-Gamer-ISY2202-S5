import argparse
import json
import re
import secrets
import subprocess
from datetime import datetime, timezone
from pathlib import Path
from time import monotonic, sleep
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import ProxyHandler, Request, build_opener

from verificar import ejecutar_pruebas, guardar_pruebas

OBJETIVO = "http://aplicacion:8080"
PROXY = "http://127.0.0.1:8090"
CONTEXTO = "Nexo Gamer"
POLITICA = "Nexo Gamer HTTP"
PATRON = r"http://aplicacion:8080(?:/(?!eventos/salir(?:[/?]|$)).*)?"
RUTAS_PRIVADAS = {
    "Cookie": r"http://aplicacion:8080/eventos/[0-9]+(?:/foto)?(?:\?.*)?",
    "Authorization": r"http://aplicacion:8080/api/eventos/[0-9]+(?:/foto)?(?:\?.*)?",
}


class Zap:
    def __init__(self, clave):
        self.clave = clave
        self.cliente = build_opener(ProxyHandler({}))

    def api(self, ruta, **parametros):
        solicitud = Request(f"{PROXY}/JSON/{ruta}/?{urlencode(parametros)}", headers={"X-ZAP-API-Key": self.clave})
        try:
            with self.cliente.open(solicitud, timeout=40) as respuesta:
                resultado = json.load(respuesta)
        except HTTPError as error:
            raise RuntimeError(f"ZAP {ruta}: {error.read().decode()}") from error
        if "code" in resultado:
            raise RuntimeError(f"ZAP {ruta}: {resultado.get('message', resultado['code'])}")
        return resultado

    def esperar(self):
        limite = monotonic() + 75
        while monotonic() < limite:
            try:
                return self.api("core/view/version")["version"]
            except (URLError, RuntimeError):
                sleep(1)
        raise RuntimeError("El servicio de ZAP no quedó disponible")

    def esperar_pasivo(self):
        limite = monotonic() + 90
        while monotonic() < limite:
            if int(self.api("pscan/view/recordsToScan")["recordsToScan"]) == 0:
                return
            sleep(1)
        raise RuntimeError("La cola de análisis pasivo no se vació")

    def regla_de_acceso(self, cabecera, valor):
        self.api("replacer/action/addRule", description=f"Sesión de prueba {cabecera}", enabled="true",
                 matchType="REQ_HEADER", matchRegex="false", matchString=cabecera, replacement=valor,
                 initiators="2", url=RUTAS_PRIVADAS[cabecera])

    def exportar(self, destino, fase):
        for formato in ("html", "json"):
            self.api("reports/action/generate", title=f"Nexo Gamer | {fase}",
                     template=f"traditional-{formato}", description="Evaluación dinámica en red local de Docker",
                     contexts=CONTEXTO, sites=OBJETIVO, reportFileName=f"reporte.{formato}", reportDir=str(destino))


def guardar(destino, nombre, datos):
    (destino / nombre).write_text(json.dumps(datos, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def fecha_actual():
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


def evaluar(zap, destino, fase):
    version = zap.esperar()
    inicio = fecha_actual()
    contexto = zap.api("context/action/newContext", contextName=CONTEXTO)["contextId"]
    zap.api("context/action/includeInContext", contextName=CONTEXTO, regex=PATRON)
    zap.api("context/action/setContextInScope", contextName=CONTEXTO, booleanInScope="true")
    zap.api("ascan/action/addScanPolicy", scanPolicyName=POLITICA, alertThreshold="MEDIUM", attackStrength="LOW")
    zap.api("ascan/action/setOptionMaxRuleDurationInMins", Integer=1)
    zap.api("ascan/action/setOptionMaxScanDurationInMins", Integer=4)
    zap.api("ascan/action/setOptionThreadPerHost", Integer=4)
    zap.api("ascan/action/setOptionInjectPluginIdInHeader", Boolean="true")

    pruebas, cabeceras, cookie, token = ejecutar_pruebas(OBJETIVO, proxy=PROXY, reforzado=fase != "antes")
    guardar_pruebas(destino, pruebas, cabeceras)
    zap.esperar_pasivo()
    zap.regla_de_acceso("Cookie", cookie)
    zap.regla_de_acceso("Authorization", "Bearer " + token)
    guardar(destino, "configuracion.json", {
        "versionZap": version,
        "fase": fase,
        "inicioUtc": inicio,
        "objetivo": OBJETIVO,
        "contexto": CONTEXTO,
        "incluir": PATRON,
        "politicaActiva": POLITICA,
        "umbral": "MEDIUM",
        "intensidad": "LOW",
        "minutosMaximosActivos": 4,
        "minutosMaximosPorRegla": 1,
        "hilosPorServidor": 4,
        "autenticacionWeb": "POST /eventos/acceso con CSRF. Cookie de sesión en rutas privadas.",
        "autenticacionApi": "POST /api/login. JWT en Authorization Bearer para rutas privadas.",
        "reglasReplacer": RUTAS_PRIVADAS,
        "solicitudesVerificadas": len(pruebas),
    })
    print(f"ZAP {version}: {len(pruebas)} comprobaciones a través del proxy", flush=True)
    escaneo = zap.api("ascan/action/scan", url=OBJETIVO, recurse="true", inScopeOnly="true",
                      scanPolicyName=POLITICA, contextId=contexto)["scan"]
    anterior = -1
    limite = monotonic() + 300
    while monotonic() < limite:
        avance = int(zap.api("ascan/view/status", scanId=escaneo)["status"])
        if avance != anterior:
            print(f"Análisis activo {avance} %", flush=True)
            anterior = avance
        if avance == 100:
            break
        sleep(3)
    else:
        raise RuntimeError("ZAP no informó el término del análisis activo")

    zap.esperar_pasivo()
    ejecuciones = zap.api("ascan/view/scans")["scans"]
    guardar(destino, "ejecucion.json", {
        "inicioUtc": inicio, "finUtc": fecha_actual(), "progreso": anterior,
        "ejecuciones": ejecuciones, "colaPasiva": 0,
        "nodos": zap.api("core/view/urls", baseurl=OBJETIVO)["urls"],
    })
    zap.exportar(destino, "Línea base" if fase == "antes" else "Verificación posterior")
    print(f"Informes de ZAP guardados en {destino}", flush=True)


if __name__ == "__main__":
    argumentos = argparse.ArgumentParser()
    argumentos.add_argument("fase", choices=("antes", "despues"))
    argumentos.add_argument("salida", type=Path)
    opciones = argumentos.parse_args()
    destino = opciones.salida.resolve()
    destino.mkdir(parents=True, exist_ok=True)

    clave = secrets.token_hex(24)
    zap = Zap(clave)
    with Path("/tmp/zap-eventos.log").open("w", encoding="utf-8") as salida:
        proceso = subprocess.Popen(
            ["zap.sh", "-daemon", "-host", "127.0.0.1", "-port", "8090",
             "-config", f"api.key={clave}", "-config", "connection.timeoutInSecs=10"],
            stdout=salida, stderr=subprocess.STDOUT,
        )
        try:
            evaluar(zap, destino, opciones.fase)
        finally:
            proceso.terminate()
            proceso.wait(timeout=20)
