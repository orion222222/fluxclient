"""Takes the sound archive out of the setup file, and nothing else."""
import io
import sys
import zipfile

outer = zipfile.ZipFile(sys.argv[1])
kit = zipfile.ZipFile(io.BytesIO(outer.read("portable-kit.zip")))
with open(sys.argv[2], "wb") as out:
    out.write(kit.read("inputs/sounds.epk"))
