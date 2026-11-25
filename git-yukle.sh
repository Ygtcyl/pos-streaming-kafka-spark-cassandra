#!/usr/bin/env bash
# SWE 307 Proje 3'ü GitHub'a yükler.
# Kullanım:  bash git-yukle.sh https://github.com/KULLANICI/REPO.git
# Önce GitHub'da BOŞ bir repo oluştur (README / .gitignore / lisans EKLEMEDEN).
set -euo pipefail
cd "$(dirname "$0")"

URL="${1:-}"
if [ -z "$URL" ]; then
  echo "Kullanım: bash git-yukle.sh <GitHub repo URL'si>"
  echo "Örnek   : bash git-yukle.sh https://github.com/kullanici/swe307-proje3.git"
  exit 1
fi

# Git kimliği yoksa sor
git config --global user.name  >/dev/null || { read -rp "Git kullanıcı adı: " n; git config --global user.name "$n"; }
git config --global user.email >/dev/null || { read -rp "Git e-posta: "      e; git config --global user.email "$e"; }

# Depoya girmeyecekler
cat > .gitignore <<'IGN'
# Derleme çıktıları
build/
.gradle/
target/
*.class
*.log

# IDE
.idea/
.vscode/
*.iml

# Proje 2'nin kendi git deposu var
BIG_DATA_P2/

# Geçici / ara dosyalar
review/
.superpowers/
setup/*-red/
setup/*-green/
setup/*-impl/
setup/02-pos-impl/
setup/*-apply.sh
setup/*-red.sh
setup/step.sh
IGN

[ -d .git ] || git init -q
git config core.fileMode false     # /mnt/c üzerinde her dosya "çalıştırılabilir" görünmesin
git config core.autocrlf input     # satır sonları LF kalsın

git add -A
# Betikler ve gradlew çalıştırılabilir olarak kaydedilsin
git ls-files -- '*.sh' '*gradlew' | xargs -r git update-index --chmod=+x

echo ">> Depoya girecek dosyalar:"
git status --short | sed 's/^/   /' | head -60
echo "   ... toplam $(git status --short | wc -l) dosya"

git commit -qm "SWE 307 Proje 3: Kafka → Spark → Cassandra veri yolu" || echo ">> (yeni commit yok, mevcut commit gönderiliyor)"
git branch -M main
git remote remove origin 2>/dev/null || true
git remote add origin "$URL"
echo ">> GitHub'a gönderiliyor: $URL"
git push -u origin main
echo ">> Tamam: $URL"
git log --oneline | head -3
