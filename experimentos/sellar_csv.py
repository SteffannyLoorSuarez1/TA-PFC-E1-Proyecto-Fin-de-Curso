from pathlib import Path
import hashlib
import argparse

def main():
    p=argparse.ArgumentParser(description='Genera SHA256SUMS de CSV originales; no sobrescribe un manifiesto existente.')
    p.add_argument('directorio',type=Path)
    a=p.parse_args()
    root=a.directorio.resolve(strict=True)
    if not root.is_dir(): p.error('Se requiere un directorio.')
    files=sorted(root.rglob('*.csv'))
    if not files: p.error('No hay CSV; no se genera un manifiesto vacio.')
    manifest=root/'SHA256SUMS'
    # Abrir en modo exclusivo evita reemplazar hashes anteriores.
    with manifest.open('x',encoding='utf-8',newline='\n') as out:
        for f in files:
            if f.is_symlink(): raise ValueError('No se admiten CSV simbolicos.')
            out.write(f'{hashlib.sha256(f.read_bytes()).hexdigest()}  {f.relative_to(root).as_posix()}\n')
    print(f'{len(files)} CSV registrados en {manifest}')

if __name__=='__main__': main()
