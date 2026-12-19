from pathlib import Path
import json
import subprocess

ROOT = Path(__file__).resolve().parents[1]
BASE = "1c08f19"
SEG = "src/main/java/cl/nexogamer/seguridad/"
EVE = "src/main/java/cl/nexogamer/eventos/"


def leer(ruta, baseline=False):
    if not baseline:
        archivo = ROOT / ruta
        return archivo.read_text(encoding="utf-8") if archivo.exists() else ""
    proceso = subprocess.run(["git", "show", f"{BASE}:{ruta}"], cwd=ROOT, capture_output=True)
    return proceso.stdout.decode("utf-8") if proceso.returncode == 0 else ""


CONTROLES = [
    ("M01", "CWE-307", "Intentos de autenticación sin límite", SEG+"ConfiguracionSeguridad.java",
     "new ControlIntentos", SEG+"ControlIntentos.java", "LIMITE = 5", "limitaIntentosYLongitudEnAmbasInterfaces"),
    ("M02", "CWE-20", "Contraseñas web de tamaño superior al límite BCrypt", SEG+"ConfiguracionSeguridad.java",
     "new ControlIntentos", SEG+"ControlIntentos.java", "length>72", "limitaIntentosYLongitudEnAmbasInterfaces"),
    ("M03", "CWE-613", "Validación insuficiente de claims temporales obligatorias JWT", SEG+"ConfiguracionSeguridad.java",
     "new ValidacionToken", SEG+"ValidacionToken.java", "fin==null", "verificaClaimsObligatoriasYRolActual"),
    ("M04", "CWE-862", "Los permisos de JWT podían quedar vigentes después de cambios en cuenta", SEG+"ConfiguracionSeguridad.java",
     "new ValidacionToken", SEG+"ValidacionToken.java", "cuentas.findById(sujeto)", "verificaClaimsObligatoriasYRolActual"),
    ("M05", "CWE-20", "Parámetros de destinos externos no acotados en enlaces de streaming", EVE+"EnlacesEventos.java",
     "case \"youtu.be\" -> consulta == null", EVE+"EnlacesEventos.java", "url.getRawFragment() != null", "rechazaParametrosYFragmentosNoAutorizados"),
]


def revisar():
    resultado = []
    for id_, cwe, riesgo, ruta, indicador, soporte, evidencia, prueba in CONTROLES:
        antes = indicador in leer(ruta, True)
        despues = indicador in leer(ruta) and evidencia in leer(soporte)
        resultado.append({"id": id_, "cwe": cwe, "riesgo": riesgo, "severidad_revision": "media",
                          "metodo": "revisión estática de código y contraste de controles",
                          "control_linea_base": antes, "control_final": despues,
                          "archivo": ruta, "implementacion": soporte, "prueba": prueba})
    print(json.dumps(resultado, ensure_ascii=False, indent=2))
    if not all(not item["control_linea_base"] and item["control_final"] for item in resultado):
        raise SystemExit(1)


if __name__ == "__main__":
    revisar()
