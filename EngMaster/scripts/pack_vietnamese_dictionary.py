"""Build the runtime dictionary from the thichhoc-dict v0.9.0 source archive."""

import gzip
import io
import json
import sys
import tarfile
from collections import defaultdict
from pathlib import Path
from string import ascii_lowercase


def normalize(word):
    return word.strip().lower().replace("’", "'")


def pack(source, destination):
    entries = {}
    aliases = {}
    with tarfile.open(source, "r:gz") as archive:
        for member in archive.getmembers():
            if not ("/dict-en-vi/data/entries/" in member.name and member.name.endswith(".jsonl")):
                continue
            with archive.extractfile(member) as shard:
                for line in shard:
                    row = json.loads(line)
                    word = normalize(row["headword"])
                    if not word or any(char in word for char in "\n\r\t"):
                        continue
                    entry = entries.setdefault(word, {
                        "headword": row["headword"], "phonetics": [], "meanings": []
                    })
                    pronunciation = row.get("pron")
                    if pronunciation and pronunciation not in entry["phonetics"]:
                        entry["phonetics"].append(pronunciation)
                    for text in row.get("senses_vi", []):
                        if text and text.strip():
                            meaning = {"partOfSpeech": row["pos"], "text": text}
                            if meaning not in entry["meanings"]:
                                entry["meanings"].append(meaning)
                    frequency = row.get("freq") or 0
                    for form in row.get("inflections", []):
                        alias = normalize(form)
                        if alias and not any(char in alias for char in "\n\r\t"):
                            choice = (frequency, word)
                            aliases[alias] = max(choice, aliases.get(alias, choice))

        license_file = next(member for member in archive.getmembers()
                            if member.name.endswith("/dict-en-vi/LICENSE-DATA"))
        destination.mkdir(parents=True, exist_ok=True)
        with archive.extractfile(license_file) as license_text:
            (destination / "ATTRIBUTION.txt").write_bytes(license_text.read())

    shards = defaultdict(list)
    for word, entry in entries.items():
        if entry["meanings"]:
            shards[word[0] if word[0] in ascii_lowercase else "other"].append(
                (word, json.dumps(entry, ensure_ascii=False, separators=(",", ":")))
            )
    for alias, (_, word) in aliases.items():
        if alias not in entries and entries[word]["meanings"]:
            shards[alias[0] if alias[0] in ascii_lowercase else "other"].append((alias, "@" + word))
    for name in (*ascii_lowercase, "other"):
        with (destination / f"{name}.tsv.gz").open("wb") as output:
            with gzip.GzipFile(fileobj=output, mode="wb", mtime=0) as compressed:
                with io.TextIOWrapper(compressed, encoding="utf-8", newline="\n") as stream:
                    for word, value in sorted(shards[name]):
                        stream.write(f"{word}\t{value}\n")


if __name__ == "__main__":
    pack(Path(sys.argv[1]), Path(__file__).resolve().parents[1] / "src/main/resources/dictionary/en-vi")
