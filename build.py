"""Build one NightLase plugin with Python 3.11+ and JDK 25, no network access."""
import os, subprocess, sys, tempfile, zipfile
from pathlib import Path

name = 'LaseSeasons'
project = Path(__file__).resolve().parent
if len(sys.argv) < 2:
    raise SystemExit('python build.py <Paper or Purpur directory> [LaseCore.jar]')
server = Path(sys.argv[1]).resolve()
libs = server / 'libraries'
api = sorted(p for p in libs.rglob('*.jar') if p.name.startswith(('purpur-api-26.3','paper-api-26.3')))
if not api:
    raise SystemExit('Missing API 26.3 under server libraries')
classpath = api + sorted((p for p in libs.rglob('*.jar') if not p.name.startswith(('purpur-api-', 'paper-api-'))), key=lambda p:p.name, reverse=True)
if name != 'LaseCore':
    core = Path(sys.argv[2]).resolve() if len(sys.argv)>2 else server/'plugins/LaseCore-1.0.0.jar'
    if not core.is_file():
        raise SystemExit('Pass the path to the LaseCore 1.0.0 JAR as the second argument')
    classpath.insert(0,core)
with tempfile.TemporaryDirectory() as temp:
    out = Path(temp)
    args = out/'classpath.txt'
    args.write_text('"'+os.pathsep.join(p.as_posix() for p in classpath)+'"',encoding='utf8')
    subprocess.run(['javac','-J-Dfile.encoding=UTF-8','-encoding','UTF-8','-proc:none','--release','25',
                    '-cp','@'+str(args),'-d',str(out),*map(str,sorted((project/'src/main/java').rglob('*.java')))],check=True)
    jar = project/(name+'-1.0.0.jar')
    with zipfile.ZipFile(jar,'w') as z:
        for root,pat in [(out,'*.class'),(project/'src/main/resources','*')]:
            for f in sorted(root.rglob(pat)):
                if f.is_file():
                    z.writestr(zipfile.ZipInfo(f.relative_to(root).as_posix()),f.read_bytes(),compress_type=zipfile.ZIP_DEFLATED)
print(jar.name)
