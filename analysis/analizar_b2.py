"""Genera resumen CSV, tablas LaTeX y graficos de B2 desde una sesion completa."""
import argparse
from collections import Counter, defaultdict
import csv
import hashlib
import json
import math
from pathlib import Path
import statistics as st

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt

FASES = ('base', 'bd_detenida', 'bd_recuperada', 'servicio_recuperado')
ETIQUETAS_FASE = {
    'base': 'Base',
    'bd_detenida': 'BD detenida',
    'bd_recuperada': 'BD recuperada',
    'servicio_recuperado': 'Servicio recuperado',
}


def resumir_estados(codigos):
    conteo = Counter(codigos)
    return ', '.join(f'{codigo} ({n})' for codigo, n in sorted(conteo.items()))


def resumir_salud(estados):
    conteo = Counter(estados)
    return ', '.join(f'{estado} ({n})' for estado, n in sorted(conteo.items()))


def verificar_integridad(sesion, csv_path, permitir_ensayo):
    if not (sesion / 'COMPLETADO.txt').exists():
        raise SystemExit('Sesion incompleta: falta COMPLETADO.txt.')
    meta = json.loads((sesion / 'entorno.json').read_text(encoding='utf-8'))
    repeticiones = int(meta['configuracion']['repeticiones'])
    if not permitir_ensayo:
        if repeticiones < 5:
            raise SystemExit('Se requieren al menos cinco repeticiones en B2.')
        manifest = sesion / 'SHA256SUMS'
        if not manifest.exists():
            raise SystemExit('Falta SHA256SUMS. Ejecute primero experimentos/sellar_csv.py.')
        esperado = hashlib.sha256(csv_path.read_bytes()).hexdigest() + '  b2.csv'
        if esperado not in manifest.read_text(encoding='utf-8').splitlines():
            raise SystemExit('El hash de b2.csv no coincide con SHA256SUMS.')
    return meta, repeticiones


def leer_filas(csv_path, repeticiones):
    por_fase = defaultdict(list)
    vistas = set()
    recuperaciones = []

    with csv_path.open(encoding='utf-8', newline='') as f:
        for fila in csv.DictReader(f):
            rep = int(fila['repeticion'])
            fase = fila['fase']
            if fase not in FASES:
                raise ValueError(f'Fase desconocida: {fase}')
            clave = (rep, fase)
            if clave in vistas:
                raise ValueError(f'Fila duplicada: {clave}')
            vistas.add(clave)

            latencia = float(fila['latencia_s'])
            if not math.isfinite(latencia) or latencia <= 0:
                raise ValueError(f'Latencia invalida en {clave}')
            codigo = int(fila['estado_http'])
            if codigo < 0:
                raise ValueError(f'Codigo HTTP invalido en {clave}')

            registro = {
                'repeticion': rep,
                'fase': fase,
                'estado_http': codigo,
                'latencia_s': latencia,
                'health_bd': fila['health_bd'],
                'health_servicio': fila['health_servicio'],
            }

            if fase == 'servicio_recuperado':
                rec = float(fila['recuperacion_s'])
                antes = int(fila['reinicios_antes'])
                despues = int(fila['reinicios_despues'])
                if not math.isfinite(rec) or rec <= 0:
                    raise ValueError(f'Tiempo de recuperacion invalido en repeticion {rep}')
                if despues <= antes:
                    raise ValueError(f'RestartCount no incremento en repeticion {rep}')
                if fila['health_servicio'] != 'healthy':
                    raise ValueError(f'Servicio no quedo healthy en repeticion {rep}')
                registro['recuperacion_s'] = rec
                registro['reinicios_antes'] = antes
                registro['reinicios_despues'] = despues
                recuperaciones.append(registro)

            por_fase[fase].append(registro)

    esperadas = {(n, f) for n in range(1, repeticiones + 1) for f in FASES}
    if vistas != esperadas:
        raise ValueError('Cobertura de repeticiones o fases incompleta.')
    recuperaciones.sort(key=lambda r: r['repeticion'])
    return por_fase, recuperaciones


def construir_resumen_fases(por_fase):
    filas = []
    for fase in FASES:
        datos = por_fase[fase]
        latencias = [d['latencia_s'] for d in datos]
        codigos = [d['estado_http'] for d in datos]
        exitos = sum(1 for c in codigos if 200 <= c < 300)
        filas.append({
            'fase': fase,
            'etiqueta': ETIQUETAS_FASE[fase],
            'n': len(datos),
            'http_observado': resumir_estados(codigos),
            'exitos_2xx': exitos,
            'errores': len(datos) - exitos,
            'health_bd': resumir_salud(d['health_bd'] for d in datos),
            'health_servicio': resumir_salud(d['health_servicio'] for d in datos),
            'latencia_media_s': st.mean(latencias),
            'latencia_de_s': st.stdev(latencias) if len(latencias) > 1 else 0.0,
            'latencia_min_s': min(latencias),
            'latencia_max_s': max(latencias),
        })
    return filas


def guardar_csv(ruta, campos, filas):
    with ruta.open('x', newline='', encoding='utf-8') as f:
        escritor = csv.DictWriter(f, fieldnames=campos)
        escritor.writeheader()
        escritor.writerows(filas)


def escapar_latex(texto):
    return str(texto).replace('_', r'\_')


def guardar_tablas_latex(salida, resumen_fases, recuperaciones):
    lineas_fases = [
        r'\begin{tabular}{lrllrr}',
        r'\toprule',
        r'Fase & $n$ & HTTP & Salud BD / Servicio & Latencia (s) & DE (s) \\',
        r'\midrule',
    ]
    for r in resumen_fases:
        salud = escapar_latex(f"{r['health_bd']} / {r['health_servicio']}")
        lineas_fases.append(
            f"{escapar_latex(r['etiqueta'])} & {r['n']} & {escapar_latex(r['http_observado'])} & {salud} "
            f"& {r['latencia_media_s']:.3f} & {r['latencia_de_s']:.3f} " + r'\\'
        )
    lineas_fases.extend([r'\bottomrule', r'\end{tabular}'])
    (salida / 'tabla_b2_fases.tex').write_text('\n'.join(lineas_fases) + '\n', encoding='utf-8')

    tiempos = [r['recuperacion_s'] for r in recuperaciones]
    media = st.mean(tiempos)
    de = st.stdev(tiempos) if len(tiempos) > 1 else 0.0
    lineas_rec = [
        r'\begin{tabular}{rrrr}',
        r'\toprule',
        r'Repeticion & Reinicios & HTTP final & Recuperacion (s) \\',
        r'\midrule',
    ]
    for r in recuperaciones:
        reinicios = f"{r['reinicios_antes']} $\\to$ {r['reinicios_despues']}"
        lineas_rec.append(
            f"{r['repeticion']} & {reinicios} & {r['estado_http']} & {r['recuperacion_s']:.3f} " + r'\\'
        )
    lineas_rec.extend([
        r'\midrule',
        f"Media $\\pm$ DE & -- & -- & {media:.3f} $\\pm$ {de:.3f} " + r'\\',
        r'\bottomrule',
        r'\end{tabular}',
    ])
    (salida / 'tabla_b2_recuperacion.tex').write_text('\n'.join(lineas_rec) + '\n', encoding='utf-8')


def generar_graficos(salida, resumen_fases, recuperaciones, nota):
    etiquetas = [r['etiqueta'] for r in resumen_fases]
    medias = [r['latencia_media_s'] for r in resumen_fases]
    desviaciones = [r['latencia_de_s'] for r in resumen_fases]
    colores = ['#527a99', '#b85450', '#208778', '#208778']

    fig, ax = plt.subplots(figsize=(7.2, 4.4))
    barras = ax.bar(etiquetas, medias, yerr=desviaciones, capsize=5, color=colores)
    for barra, fila in zip(barras, resumen_fases):
        altura = barra.get_height() + fila['latencia_de_s']
        ax.text(
            barra.get_x() + barra.get_width() / 2,
            altura,
            fila['http_observado'],
            ha='center',
            va='bottom',
            fontsize=8,
        )
    ax.set_ylabel('Latencia HTTP (s)')
    ax.set_title('B2: latencia y respuesta por fase', pad=28)
    ax.text(0.5, 1.02, nota, transform=ax.transAxes, ha='center', fontsize=8)
    fig.tight_layout()
    fig.savefig(salida / 'b2_latencia_fases.png', dpi=180)
    plt.close(fig)

    reps = [str(r['repeticion']) for r in recuperaciones]
    tiempos = [r['recuperacion_s'] for r in recuperaciones]
    media_rec = st.mean(tiempos)

    fig, ax = plt.subplots(figsize=(6.8, 4.2))
    ax.bar(reps, tiempos, color='#208778', label='Tiempo por repeticion')
    ax.axhline(media_rec, color='#333333', linestyle='--', linewidth=1.2, label=f'Media: {media_rec:.3f} s')
    ax.set_xlabel('Repeticion')
    ax.set_ylabel('Tiempo de recuperacion (s)')
    ax.set_title('B2: recuperacion automatica del microservicio', pad=28)
    ax.text(0.5, 1.02, nota, transform=ax.transAxes, ha='center', fontsize=8)
    ax.legend(frameon=False, fontsize=8)
    fig.tight_layout()
    fig.savefig(salida / 'b2_recuperacion_servicio.png', dpi=180)
    plt.close(fig)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('sesion', type=Path)
    parser.add_argument('--salida', type=Path, required=True)
    parser.add_argument('--permitir-ensayo', action='store_true')
    args = parser.parse_args()

    csv_path = args.sesion / 'b2.csv'
    if not csv_path.exists():
        parser.error('No se encontro b2.csv en el directorio indicado.')

    _, repeticiones = verificar_integridad(args.sesion, csv_path, args.permitir_ensayo)
    por_fase, recuperaciones = leer_filas(csv_path, repeticiones)
    resumen_fases = construir_resumen_fases(por_fase)

    tiempos = [r['recuperacion_s'] for r in recuperaciones]
    resumen_rec = [{
        'n': len(tiempos),
        'media_s': st.mean(tiempos),
        'desviacion_s': st.stdev(tiempos) if len(tiempos) > 1 else 0.0,
        'min_s': min(tiempos),
        'max_s': max(tiempos),
        'mediana_s': st.median(tiempos),
    }]

    args.salida.mkdir(parents=True, exist_ok=False)
    guardar_csv(args.salida / 'resumen_b2_fases.csv', list(resumen_fases[0]), resumen_fases)
    guardar_csv(args.salida / 'resumen_b2_recuperacion.csv', list(resumen_rec[0]), resumen_rec)
    guardar_tablas_latex(args.salida, resumen_fases, recuperaciones)

    nota = (
        'ENSAYO O SIN SELLAR - no corresponde a resultados definitivos'
        if args.permitir_ensayo
        else 'Medias y desviacion estandar muestral'
    )
    generar_graficos(args.salida, resumen_fases, recuperaciones, nota)

    procedencia = {
        'sesion': str(args.sesion.resolve()),
        'repeticiones': repeticiones,
        'modo': 'ensayo' if args.permitir_ensayo else 'definitivo',
        'sha256_b2_csv': hashlib.sha256(csv_path.read_bytes()).hexdigest(),
        'advertencia': nota,
    }
    (args.salida / 'procedencia.json').write_text(
        json.dumps(procedencia, ensure_ascii=False, indent=2),
        encoding='utf-8',
    )
    print('Analisis generado en', args.salida)


if __name__ == '__main__':
    main()
