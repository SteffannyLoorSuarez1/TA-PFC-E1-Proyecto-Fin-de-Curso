"""Analiza B3 desde CSV sellados; calcula p95 exacto y variabilidad entre ejecuciones."""
import argparse,collections,csv,hashlib,json,math,statistics
from pathlib import Path
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("sesion",type=Path)
    p.add_argument("--salida",type=Path,required=True)
    a=p.parse_args()
    root=a.sesion
    if not (root/"COMPLETADO.txt").exists(): p.error("La sesion no esta completa")
    for line in (root/"SHA256SUMS").read_text(encoding="utf-8").splitlines():
        digest,name=line.split("  ",1)
        if hashlib.sha256((root/name).read_bytes()).hexdigest()!=digest:
            p.error("Hash diferente: "+name)
    result=[]
    for n in (1,3):
        for rep in (1,2,3):
            f=root/f"r{rep}-n{n}.csv"
            rows=list(csv.DictReader(f.open(encoding="utf-8",newline="")))
            counts=collections.Counter(r["cliente"] for r in rows)
            meta=json.loads(f.with_suffix(".json").read_text(encoding="utf-8"))
            if len(rows)!=500 or len(counts)!=20 or set(counts.values())!={25} or meta["pico_usuarios"]!=20:
                raise ValueError("Carga incompleta: "+str(f))
            lat=sorted(float(r["latencia_ms"]) for r in rows)
            errors=sum(r["estado_http"]!="200" or bool(r["error"]) for r in rows)
            upstreams=collections.Counter(r["upstream"] for r in rows)
            ips=json.loads(f.with_suffix(".contenedores.json").read_text(encoding="utf-8"))
            known={ip+":8080" for obj in ips for ip in obj["ips"]}
            if not set(upstreams).issubset(known) or len(upstreams)!=n:
                raise ValueError("Los destinos no coinciden con las replicas inspeccionadas")
            result.append(dict(replicas=n,repeticion=rep,solicitudes=500,clientes=20,
                media_ms=statistics.mean(lat),p95_ms=lat[math.ceil(.95*len(lat))-1],
                rps=len(rows)/meta["duracion_s"],errores=errors,errores_pct=100*errors/len(rows),
                duracion_s=meta["duracion_s"],upstreams=dict(upstreams),
                csv_sha256=hashlib.sha256(f.read_bytes()).hexdigest()))
    summaries=[]
    for n in (1,3):
        group=[r for r in result if r["replicas"]==n]
        summary={"replicas":n,"repeticiones":3}
        for key in ("media_ms","p95_ms","rps","errores_pct"):
            values=[r[key] for r in group]
            summary[key]={"media":statistics.mean(values),"desviacion_muestral":statistics.stdev(values)}
        summaries.append(summary)
    one,three=summaries
    contrast={
        "variacion_rps_pct":100*(three["rps"]["media"]/one["rps"]["media"]-1),
        "reduccion_p95_pct":100*(1-three["p95_ms"]["media"]/one["p95_ms"]["media"]),
        "errores_menores_uno_pct":all(r["errores_pct"]<1 for r in result)}
    contrast["hipotesis_conjunta"]=contrast["variacion_rps_pct"]>=20 and contrast["reduccion_p95_pct"]>=10 and contrast["errores_menores_uno_pct"]
    out=a.salida;out.mkdir(parents=True,exist_ok=False)
    report={"sesion":root.as_posix(),"ejecuciones":result,"resumen":summaries,"contraste":contrast,
            "fuente_analizador_sha256":hashlib.sha256(Path(__file__).read_bytes()).hexdigest(),
            "p95":"rango mas proximo, ceil(0.95*n)","rps":"500 / intervalo primera solicitud a ultima respuesta"}
    (out/"resumen.json").write_text(json.dumps(report,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    keys=["replicas","repeticion","solicitudes","clientes","media_ms","p95_ms","rps","errores","errores_pct","duracion_s"]
    with (out/"ejecuciones.csv").open("x",encoding="utf-8",newline="") as f:
        w=csv.DictWriter(f,fieldnames=keys,extrasaction="ignore");w.writeheader();w.writerows(result)
    table=[r"\begin{tabular}{rrrrrr}",r"\toprule Réplicas & Rep. & Media (ms) & p95 (ms) & Solic./s & Errores\\",r"\midrule"]
    for r in result:
        table.append(f'{r["replicas"]} & {r["repeticion"]} & {r["media_ms"]:.2f} & {r["p95_ms"]:.2f} & {r["rps"]:.2f} & {r["errores"]}/500'+r"\\")
    table.extend([r"\bottomrule",r"\end{tabular}"])
    (out/"tabla_b3.tex").write_text("\n".join(table)+"\n",encoding="utf-8")
    table=[r"\begin{tabular}{rccc}",r"\toprule Réplicas & Media (ms) & p95 (ms) & Solic./s\\",r"\midrule"]
    for r in summaries:
        cells=[f'{r[k]["media"]:.2f} $\\pm$ {r[k]["desviacion_muestral"]:.2f}' for k in ("media_ms","p95_ms","rps")]
        table.append(str(r["replicas"])+" & "+" & ".join(cells)+r"\\")
    table.extend([r"\bottomrule",r"\end{tabular}"])
    (out/"tabla_resumen_b3.tex").write_text("\n".join(table)+"\n",encoding="utf-8")
    fig,axes=plt.subplots(1,3,figsize=(12,3.6))
    for ax,key,title in zip(axes,("media_ms","p95_ms","rps"),("Latencia media (ms)","p95 exacto (ms)","Solicitudes por segundo")):
        ax.bar([1,3],[r[key]["media"] for r in summaries],yerr=[r[key]["desviacion_muestral"] for r in summaries],width=.9,capsize=5,color=["#2878a3","#d88627"])
        for r in result:ax.scatter(r["replicas"],r[key],color="black",s=18,zorder=3)
        ax.set_xticks([1,3],["1 replica","3 replicas"]);ax.set_title(title);ax.grid(axis="y",alpha=.2)
    fig.suptitle("B3: tres ejecuciones por escenario; puntos = mediciones; barras = media y DE")
    fig.tight_layout();fig.savefig(out/"b3_comparacion.png",dpi=180);plt.close(fig)
    with (out/"SHA256SUMS").open("x",encoding="utf-8",newline="\n") as f:
        for file in sorted(out.iterdir()):
            if file.name!="SHA256SUMS":f.write(hashlib.sha256(file.read_bytes()).hexdigest()+"  "+file.name+"\n")
    print(json.dumps(contrast,ensure_ascii=True))
if __name__=="__main__":main()
