"""Build the offline Android Python entry point from pinned wheels."""
import hashlib, pathlib, zipfile, sys, subprocess, tempfile
out=pathlib.Path('src/main/res/raw/ytdlp')
out.parent.mkdir(exist_ok=True,parents=True)
pins={'yt-dlp==2026.12.12':'76b13e5485f34841bf10807be1103bb9d8e0551c0aef9aedbfd0e8eb69d9d974',
      'yt-dlp-ejs==0.9.0':'26645e3c6ef8cf9fe1ecd99fbbc56c4e2571ee00d0e405bf042b8ceeed55659b'}
with tempfile.TemporaryDirectory() as temp:
    if len(sys.argv)==1:
        subprocess.run([sys.executable,'-m','pip','download','--only-binary=:all:','--no-deps','-d',temp,*pins],check=True)
    wheels=list(pathlib.Path(sys.argv[1] if len(sys.argv)>1 else temp).glob('*.whl'))
    if {hashlib.sha256(f.read_bytes()).hexdigest() for f in wheels}!=set(pins.values()):
        raise ValueError('Wheel checksum mismatch')
    with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
        z.writestr('__main__.py','from yt_dlp import main\nmain()\n')
        for f in sorted(wheels):
            with zipfile.ZipFile(f) as w:
                for n in w.namelist():z.writestr(n,w.read(n))
