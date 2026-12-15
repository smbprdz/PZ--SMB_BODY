"""Build of the SMB BODY Java part for ZombieBuddy (media/java/SMB_PED.jar), official ZombieBuddy system only.

Usage (from the repository root):
    python build_zombiebuddy.py --game-jar <projectzomboid.jar 42.22.2> --zombiebuddy <ZombieBuddy.jar 2.3.4>
        --jdk <JDK 25 folder> --out <new folder>

- Copies source/Development/modulo/src/main/java to the output folder, generates PedRoupaProntosDados.java there from
  source/Development/modulo/dados/prontos.bin (the tree of the repository is never written) and compiles against the
  pinned 42.22.2 game JAR and ZombieBuddy 2.3.4, twice, requiring the same bytes.
- Source gates: no typographic dash; no Java comment, except the skin layer contract com.simbaproduz.comum.CamadasDaPeleV1,
  which must be the exact file the SMB Tattoo carries (pinned by hash) and compile to the same class bytes.
- JAR gates: only com/simbaproduz/ped/** and the contract; the ZombieBuddy package com.simbaproduz.ped holds only Main,
  PedEntrada, PedEncaixe and PedPatch classes; nothing the natural form forbids (java/lang/instrument, Instrumentation,
  ClassFileTransformer, g_instrumentation, retransformClasses, java/lang/classfile, objectweb/asm, ClassWriter).
- Compares the JAR with Contents/mods/SMB_PED/42/media/java/SMB_PED.jar and prints SAME_AS_CONTENTS when they are
  identical.
"""
import argparse
import hashlib
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
MODULE = REPO / "source" / "Development" / "modulo"
SRC = MODULE / "src" / "main" / "java"
PRONTOS = MODULE / "dados" / "prontos.bin"
PRONTOS_PIN = "9516FD586E70B0B4515B"
GERADOR = REPO / "source" / "Tools" / "gerar_prontos_dados.py"
PRONTOS_JAVA = Path("com") / "simbaproduz" / "ped" / "runtime" / "PedRoupaProntosDados.java"
MOD = REPO / "Contents" / "mods" / "SMB_PED"
GAME_PIN = "3C4A7C5F149D784758C6FB5F8FA85F3A21D572E38BC081400E89035F8120D287"
JDK = Path()
ZOMBIEBUDDY = Path()
ZOMBIEBUDDY_PIN = "EB79B9876332010733A8E0D7CE4FE0377846059A9E28859029E2A0FB449F6CF2"
CONTRATO = Path("com") / "simbaproduz" / "comum" / "CamadasDaPeleV1.java"
CONTRATO_PIN = "924F23866ED297A8D5F2A8EFA2ECFA63A8D7F530C09523C15577B5EDF8F3E8F7"
CONTRATO_CLASSES = {
    "com/simbaproduz/comum/CamadasDaPeleV1.class": "2CB540F1E57DA1BB6B29EADE10FDEAF580264469394BCEFFA257D988C70B4EB5",
    "com/simbaproduz/comum/CamadasDaPeleV1$Passo.class": "36628E23FEAAB1B00BC83095EC119CD052E8978CBD0C93095B49C5E2029A3147",
}
PATCHES = 39
DATE = "2026-07-28T00:00:00Z"
FORBIDDEN = [b"java/lang/instrument", b"Instrumentation", b"ClassFileTransformer", b"g_instrumentation",
             b"retransformClasses", b"java/lang/classfile", b"objectweb/asm", b"ClassWriter"]


def sha(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def run(cmd: list, cwd: Path | None = None) -> str:
    result = subprocess.run([str(c) for c in cmd], cwd=cwd, capture_output=True, text=True, encoding="utf-8",
                            errors="replace")
    if result.returncode != 0:
        raise SystemExit(f"failed ({result.returncode}): {' '.join(map(str, cmd))}\n{result.stdout}\n{result.stderr}")
    return result.stdout + result.stderr


def version() -> str:
    for line in (MOD / "42" / "mod.info").read_text(encoding="utf-8").splitlines():
        if line.startswith("version="):
            return line.split("=", 1)[1].strip()
    raise SystemExit("mod.info without version")


def gates(tree: Path) -> list[Path]:
    sources = sorted(tree.rglob("*.java"))
    for source in sources:
        text = source.read_text(encoding="utf-8")
        if any(c in text for c in ("\u2014", "\u2013", "\u2015")):
            raise SystemExit(f"typographic dash in {source.name}")
        if source.resolve() == (tree / CONTRATO).resolve():
            if sha(source) != CONTRATO_PIN:
                raise SystemExit("CamadasDaPeleV1.java differs from the contract the SMB Tattoo carries")
            continue
        if "//" in text or "/*" in text or "*/" in text:
            raise SystemExit(f"Java comment gate rejected: {source}")
    return sources


def build_once(label: str, out: Path, tree: Path, game_jar: Path, manifest: Path) -> Path:
    classes = out / label / "classes"
    classes.mkdir(parents=True)
    sources = [str(p) for p in sorted(tree.rglob("*.java"))]
    run([JDK / "javac.exe", "-encoding", "UTF-8", "--release", "25", "-Xlint:all,-restricted", "-Werror", "-classpath",
         f"{game_jar};{ZOMBIEBUDDY}", "-d", classes] + sources)
    jar = out / f"SMB_PED.{label}.jar"
    run([JDK / "jar.exe", "--create", "--file", jar, "--manifest", manifest, f"--date={DATE}", "-C", classes, "."])
    return jar


def check_entries(jar: Path) -> list[str]:
    with zipfile.ZipFile(jar) as archive:
        names = archive.namelist()
        found = []
        for name in names:
            if name.endswith(".class"):
                data = archive.read(name)
                found += [f"{name}: {f.decode()}" for f in FORBIDDEN if f in data]
        for name, pin in CONTRATO_CLASSES.items():
            if name not in names or hashlib.sha256(archive.read(name)).hexdigest().upper() != pin:
                raise SystemExit(f"contract class differs from the SMB Tattoo one: {name}")
    if found:
        raise SystemExit("the JAR uses what the natural form forbids:\n" + "\n".join(found))
    classes = [n for n in names if n.endswith(".class")]
    foreign = [n for n in classes if not n.startswith("com/simbaproduz/ped/") and n not in CONTRATO_CLASSES]
    if foreign:
        raise SystemExit(f"foreign classes in the JAR: {foreign}")
    probes = [n for n in classes if re.search(r"/[^/$]*(Probe|Prova|Test|Agent|Premain|Lab)[^/$]*(\$[^/]*)?\.class$", n)]
    if probes:
        raise SystemExit(f"probe classes in the JAR: {probes}")
    mains = [n for n in classes if n.endswith("/Main.class")]
    if mains != ["com/simbaproduz/ped/Main.class"]:
        raise SystemExit(f"ZombieBuddy entry outside com.simbaproduz.ped: {mains}")
    entry = sorted(n for n in classes if re.fullmatch(r"com/simbaproduz/ped/[^/]+\.class", n))
    strange = [n for n in entry if not re.match(r"(Main|PedEntrada|PedEncaixe|PedPatch[A-Za-z]+)[.$]", n.split("/")[-1])]
    if strange:
        raise SystemExit(f"only Main, PedEntrada, PedEncaixe and PedPatch classes may live in com.simbaproduz.ped: {strange}")
    patches = [n for n in entry if re.fullmatch(r"com/simbaproduz/ped/PedPatch[A-Za-z]+\.class", n)]
    if len(patches) != PATCHES:
        raise SystemExit(f"expected {PATCHES} @Patch classes, found {len(patches)}")
    for required in ("com/simbaproduz/ped/runtime/PedFisico.class", "com/simbaproduz/ped/runtime/PedLua.class",
                     "com/simbaproduz/ped/runtime/PedNiveis.class", "com/simbaproduz/ped/runtime/PedPintura.class",
                     "com/simbaproduz/ped/runtime/PedRoupaCobertura.class", "com/simbaproduz/ped/runtime/PedRoupaProntosDados.class"):
        if required not in names:
            raise SystemExit(f"JAR incomplete: {required}")
    for gone in ("PedTransformador", "PedRoupaTransformador", "PedFalaTransformador", "PedRuntimeModule"):
        if f"com/simbaproduz/ped/runtime/{gone}.class" in names:
            raise SystemExit(f"Runtime era class still in the JAR: {gone}")
    return names


def main() -> int:
    global JDK, ZOMBIEBUDDY
    parser = argparse.ArgumentParser()
    parser.add_argument("--game-jar", required=True)
    parser.add_argument("--zombiebuddy", required=True)
    parser.add_argument("--jdk", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    JDK = Path(args.jdk) / "bin"
    ZOMBIEBUDDY = Path(args.zombiebuddy)
    out = Path(args.out)
    if out.exists():
        raise SystemExit(f"output folder already exists: {out}")
    game_jar = Path(args.game_jar)
    if sha(game_jar) != GAME_PIN:
        raise SystemExit("projectzomboid.jar is not the 42.22.2 build this jar was made with")
    if sha(ZOMBIEBUDDY) != ZOMBIEBUDDY_PIN:
        raise SystemExit("ZombieBuddy.jar is not the 2.3.4 build this jar was made with")
    if not sha(PRONTOS).startswith(PRONTOS_PIN):
        raise SystemExit("prontos.bin off its pin")
    out.mkdir(parents=True)
    tree = out / "src"
    shutil.copytree(SRC, tree)
    run([sys.executable, "-I", GERADOR, PRONTOS, tree / PRONTOS_JAVA, "roupa-prontos-20261115-pacote-100"])
    gates(tree)
    manifest = out / "MANIFEST.MF"
    manifest.write_bytes((f"Manifest-Version: 1.0\nImplementation-Title: SMB BODY\nImplementation-Version: {version()}\n"
                          "Implementation-Vendor-Id: com.simbaproduz\n\n").encode("utf-8"))
    first = build_once("primary", out, tree, game_jar, manifest)
    second = build_once("repro", out, tree, game_jar, manifest)
    if sha(first) != sha(second):
        raise SystemExit("SMB_PED.jar is not byte-reproducible")
    jar = out / "SMB_PED.jar"
    first.rename(jar)
    second.unlink()
    names = check_entries(jar)
    print(f"JAR {jar} {sha(jar)} entries={len(names)}")
    print(f"BUILD_PED_ZOMBIEBUDDY_PASS sha256={sha(jar)}")
    published = MOD / "42" / "media" / "java" / "SMB_PED.jar"
    print(f"CONTENTS {published} {sha(published)}")
    if sha(jar) != sha(published):
        raise SystemExit("the built jar is NOT the same as the one in Contents")
    print("SAME_AS_CONTENTS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
