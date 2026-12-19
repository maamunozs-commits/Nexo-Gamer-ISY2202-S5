import argparse
import base64
import csv
import json
import re
from http.cookiejar import CookieJar
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import HTTPCookieProcessor, HTTPRedirectHandler, ProxyHandler, Request, build_opener

CUENTAS = (
    ("jugador@nexogamer.test", "NexoDemo!27A", "JUGADOR"),
    ("invitado@nexogamer.test", "NexoDemo!27B", "JUGADOR"),
    ("organizador@nexogamer.test", "NexoDemo!27C", "ORGANIZADOR"),
)

FILTROS = {
    "nombre": "Arena",
    "videojuego": "Valorant",
    "categoria": "Torneo",
    "pais": "Chile",
    "ciudad": "Santiago",
    "fecha": "2026-11-21",
    "modalidad": "Presencial",
}

CABECERAS = (
    "Content-Type", "Content-Security-Policy", "X-Frame-Options", "X-Content-Type-Options",
    "Referrer-Policy", "Permissions-Policy", "Cache-Control",
)


class SinRedireccion(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class Cliente:
    def __init__(self, base, proxy=None):
        self.base = base.rstrip("/")
        self.cookies = CookieJar()
        self.navegador = build_opener(
            ProxyHandler({"http": proxy} if proxy else {}),
            HTTPCookieProcessor(self.cookies),
            SinRedireccion(),
        )

    def peticion(self, ruta, metodo="GET", cuerpo=None, cabeceras=None):
        solicitud = Request(self.base + ruta, cuerpo, cabeceras or {}, method=metodo)
        try:
            respuesta = self.navegador.open(solicitud, timeout=20)
        except HTTPError as error:
            respuesta = error
        with respuesta:
            return respuesta.code, respuesta.headers, respuesta.read()


def ejecutar_pruebas(base, proxy=None, reforzado=False):
    publico = Cliente(base, proxy)
    web = Cliente(base, proxy)
    pruebas = []
    respuestas = {}

    def comprobar(nombre, cliente, ruta, esperado, metodo="GET", cuerpo=None, cabeceras=None):
        codigo, encabezados, datos = cliente.peticion(ruta, metodo, cuerpo, cabeceras)
        pruebas.append((nombre, metodo, ruta, esperado, codigo))
        if codigo != esperado:
            raise RuntimeError(f"{nombre}: {metodo} {ruta} devolvió {codigo}, se esperaba {esperado}")
        return encabezados, datos

    def csrf(cliente, ruta):
        _, datos = comprobar("Formulario con CSRF", cliente, ruta, 200)
        return re.search(rb'name="_csrf"[^>]*value="([^"]+)"', datos)[1].decode()

    def entrar(cliente, correo, clave, destino="/eventos/buscar"):
        formulario = urlencode({"correo": correo, "clave": clave, "_csrf": csrf(cliente, "/eventos/acceso")})
        encabezados, _ = comprobar("Login de página con CSRF", cliente, "/eventos/acceso", 302, "POST",
                                    formulario.encode(), {"Content-Type": "application/x-www-form-urlencoded"})
        assert urlsplit(encabezados["Location"]).path == destino

    def token_api(correo, clave, esperado):
        return comprobar("Login de API", publico, "/api/login", esperado, "POST",
                         json.dumps({"correo": correo, "clave": clave}).encode(), {"Content-Type": "application/json"})

    def registrar(nombre, encabezados):
        respuestas[nombre] = {clave: encabezados.get(clave) for clave in CABECERAS}

    comprobar("Redirección de inicio", publico, "/", 302)
    cabecera, inicio = comprobar("Inicio público", publico, "/eventos", 200)
    assert b"Eventos recientes" in inicio and b"Eventos populares" in inicio and b"Pixel Lab" in inicio
    registrar("GET /eventos", cabecera)
    comprobar("Hoja de estilos", publico, "/css/estilos.css", 200)
    comprobar("Fotografía pública", publico, "/img/arena.jpg", 200)
    comprobar("Búsqueda pública", publico, "/eventos/buscar", 200)
    _, semillas = comprobar("Fecha de evento de prueba vigente", publico,
                            "/api/eventos?" + urlencode({"nombre": "Arena Valorant Santiago"}), 200)
    filtros = dict(FILTROS)
    filtros["fecha"] = next(e["fecha"] for e in json.loads(semillas)["eventos"] if e["id"] == 1)
    consulta = urlencode(filtros)
    _, busqueda = comprobar("Búsqueda web con siete filtros", publico, "/eventos/buscar?" + consulta, 200)
    assert b"Arena Valorant Santiago" in busqueda and b"Circuito Rocket League" not in busqueda

    _, datos = comprobar("API de inicio pública", publico, "/api/eventos/inicio", 200)
    inicio_api = json.loads(datos)
    assert len(inicio_api["recientes"]) == len(inicio_api["populares"]) == 3
    assert inicio_api["avisos"][0]["marca"] == "Pixel Lab"
    _, datos = comprobar("API pública con filtros", publico, "/api/eventos?" + consulta, 200)
    resultado = json.loads(datos)
    assert resultado["total"] == 1 and resultado["eventos"][0]["id"] == 1
    assert "requisitos" not in resultado["eventos"][0]
    _, datos = comprobar("Búsqueda por ciudad con acento", publico, "/api/eventos?ciudad=Bogota", 200)
    assert json.loads(datos)["eventos"][0]["ciudad"] == "Bogotá"
    comprobar("Fecha inválida", publico, "/api/eventos?fecha=ayer", 400)
    _, datos = comprobar("Entrada de inyección SQL", publico, "/api/eventos?" + urlencode({"nombre": "' OR 1=1 --"}), 200)
    assert json.loads(datos)["total"] == 0
    _, datos = comprobar("Texto de búsqueda escapado", publico,
                         "/eventos/buscar?" + urlencode({"nombre": "<script>alert(1)</script>"}), 200)
    assert b"<script>alert(1)</script>" not in datos and b"&lt;script&gt;" in datos

    encabezados, _ = comprobar("Detalle web sin sesión", publico, "/eventos/1", 302)
    assert urlsplit(encabezados["Location"]).path == "/eventos/acceso"
    comprobar("Foto web sin sesión", publico, "/eventos/1/foto", 302)
    comprobar("Detalle API sin token", publico, "/api/eventos/1", 401)
    comprobar("Foto API sin token", publico, "/api/eventos/1/foto", 401)

    comprobar("Login web sin CSRF", web, "/eventos/acceso", 403, "POST", b"correo=incorrecto",
              {"Content-Type": "application/x-www-form-urlencoded"})
    entrar(web, *CUENTAS[0][:2])
    cabecera, detalle = comprobar("Detalle web autenticado", web, "/eventos/1", 200)
    assert b"Ficha del evento" in detalle and b"Liga Pixel Chile" in detalle
    registrar("GET /eventos/1 con sesión", cabecera)
    comprobar("Detalle de evento en línea", web, "/eventos/2", 200)
    comprobar("Foto web autenticada", web, "/eventos/1/foto", 200)
    comprobar("Evento web inexistente", web, "/eventos/99999", 404)
    comprobar("Cierre sin CSRF rechazado", web, "/eventos/salir", 403, "POST", b"")
    salida = urlencode({"_csrf": csrf(web, "/eventos/1")}).encode()
    comprobar("Cierre de sesión web", web, "/eventos/salir", 302, "POST", salida,
              {"Content-Type": "application/x-www-form-urlencoded"})
    comprobar("Detalle después del cierre", web, "/eventos/1", 302)
    entrar(web, *CUENTAS[0][:2], destino="/eventos/1")
    cookie = next(cookie for cookie in web.cookies if cookie.name == "JSESSIONID")
    respuestas["Atributos de la cookie de sesión"] = {
        clave: True for clave in cookie._rest if clave in ("HttpOnly", "SameSite")
    }
    respuestas["Atributos de la cookie de sesión"]["Secure"] = cookie.secure

    token_api(CUENTAS[0][0], "Incorrecta", 401)
    token = None
    for correo, clave, rol in CUENTAS:
        encabezados, datos = token_api(correo, clave, 200)
        assert encabezados.get("Set-Cookie") is None
        respuesta = json.loads(datos)
        assert respuesta["tipo"] == "Bearer" and respuesta["expiraEn"] == 900 and respuesta["roles"] == [rol]
        jwt = respuesta["token"]
        parte = jwt.split(".")[1]
        reclamos = json.loads(base64.urlsafe_b64decode(parte + "=" * (-len(parte) % 4)))
        assert reclamos["exp"] - reclamos["iat"] == 900 and reclamos["iss"] == "nexo-gamer"
        assert "api-eventos" in reclamos["aud"]
        registrar("POST /api/login", encabezados)
        autorizacion = {"Authorization": "Bearer " + jwt}
        cabecera, datos = comprobar("Detalle API con rol " + rol, publico, "/api/eventos/1", 200,
                                     cabeceras=autorizacion)
        assert json.loads(datos)["organizador"] == "Liga Pixel Chile"
        registrar("GET /api/eventos/1 con JWT", cabecera)
        if token is None:
            token = jwt
    autorizacion = {"Authorization": "Bearer " + token}
    comprobar("Foto API autenticada", publico, "/api/eventos/1/foto", 200, cabeceras=autorizacion)
    comprobar("API privada ignora sesión web", web, "/api/eventos/1", 401)
    comprobar("Evento API inexistente", publico, "/api/eventos/99999", 404, cabeceras=autorizacion)
    comprobar("Ruta API fuera de la lista permitida", publico, "/api/cuentas", 403, cabeceras=autorizacion)
    comprobar("JWT modificado", publico, "/api/eventos/1", 401,
              cabeceras={"Authorization": "Bearer " + token.rsplit(".", 1)[0] + ".invalida"})
    comprobar("Método de escritura no habilitado", publico, "/api/eventos/1", 403, "DELETE", cabeceras=autorizacion)

    if reforzado:
        for ruta in ("GET /eventos", "GET /eventos/1 con sesión"):
            assert "frame-ancestors 'none'" in respuestas[ruta]["Content-Security-Policy"]
            assert respuestas[ruta]["Referrer-Policy"] == "no-referrer"
    return pruebas, respuestas, "JSESSIONID=" + cookie.value, token


def guardar_pruebas(destino, pruebas, cabeceras):
    destino.mkdir(parents=True, exist_ok=True)
    with (destino / "pruebas-http.csv").open("w", encoding="utf-8-sig", newline="") as archivo:
        escritor = csv.writer(archivo)
        escritor.writerow(("Prueba", "Método", "Ruta", "Esperado", "Obtenido"))
        escritor.writerows(pruebas)
    (destino / "cabeceras.json").write_text(json.dumps(cabeceras, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    argumentos = argparse.ArgumentParser()
    argumentos.add_argument("--base", default="http://127.0.0.1")
    argumentos.add_argument("--salida", type=Path)
    argumentos.add_argument("--reforzado", action="store_true")
    opciones = argumentos.parse_args()
    pruebas, cabeceras, _, _ = ejecutar_pruebas(opciones.base, reforzado=opciones.reforzado)
    if opciones.salida:
        guardar_pruebas(opciones.salida, pruebas, cabeceras)
    print(f"{len(pruebas)} comprobaciones HTTP correctas.")
