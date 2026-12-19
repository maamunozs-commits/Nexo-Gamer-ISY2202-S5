from argparse import ArgumentParser
import json
from pathlib import Path
from xml.etree import ElementTree


PRESENTACION = {'ControladorPaginas', 'ControladorComunidadWeb', 'ModeloNavegacion', 'ControladorCuentasWeb'}


def medir(informe):
    grupos = {'frontend': [], 'backend': []}
    for clase in ElementTree.parse(informe).findall('./package/class'):
        nombre = clase.attrib['name'].rsplit('/', 1)[-1].split('$', 1)[0]
        grupos['frontend' if nombre in PRESENTACION else 'backend'].append(clase)

    resultado = {}
    for capa, clases in grupos.items():
        resultado[capa] = {}
        for tipo in ('LINE', 'BRANCH'):
            contadores = [contador for clase in clases for contador in clase.findall('counter')
                          if contador.attrib['type'] == tipo]
            cubiertas = sum(int(c.attrib['covered']) for c in contadores)
            total = cubiertas + sum(int(c.attrib['missed']) for c in contadores)
            if total == 0:
                raise ValueError(f'No se encontraron elementos de {capa} en el informe.')
            resultado[capa][tipo.lower()] = {'cubiertas': cubiertas, 'total': total,
                                              'porcentaje': 100 * cubiertas / total}
    return resultado


if __name__ == '__main__':
    opciones = ArgumentParser()
    opciones.add_argument('informe', type=Path, nargs='?', default=Path('target/site/jacoco/jacoco.xml'))
    opciones.add_argument('--minimo', type=float, default=90)
    args = opciones.parse_args()
    resultado = medir(args.informe)
    print(json.dumps(resultado, ensure_ascii=False, indent=2))
    if any(valores['line']['porcentaje'] < args.minimo for valores in resultado.values()):
        raise SystemExit(1)
