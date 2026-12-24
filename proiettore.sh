#!/bin/bash
# Da eseguire sul Mac, connesso allo stesso Wi-Fi del proiettore.
set -u
cd "$(dirname "$0")" || exit 1
PKG=it.proiettore.home
HOME_ACT=$PKG/.HomeActivity
STOCK="com.google.android.apps.tv.launcherx com.google.android.tungsten.setupwraith"
TARGET_FILE=.proiettore-indirizzo

die() { echo "ERRORE: $*" >&2; exit 1; }
sh_() { adb -s "$TARGET" shell "$@" </dev/null | tr -d '\r'; }
ask() { local r; read -r -p "$1 [s/N] " r; [ "$r" = s ] || [ "$r" = S ]; }

need_target() {
  [ -f "$TARGET_FILE" ] || die "prima esegui: ./proiettore.sh collega"
  TARGET=$(cat "$TARGET_FILE")
  adb connect "$TARGET" >/dev/null 2>&1
  [ "$(adb -s "$TARGET" get-state 2>/dev/null)" = device ] ||
    die "proiettore non raggiungibile o non autorizzato ($TARGET). Riesegui: ./proiettore.sh collega"
}

# Vero se, premendo Home, compare la nostra schermata.
home_is_ours() {
  sh_ input keyevent KEYCODE_HOME >/dev/null
  sleep 4
  sh_ dumpsys activity activities | grep -E 'ResumedActivity' | grep -q "$PKG/"
}

restore() {
  local p
  for p in $STOCK; do sh_ pm enable "$p"; done
}

collega() {
  local a c
  read -r -p "Android chiede un codice di associazione (Debug wireless)? [s/N] " a
  if [ "$a" = s ] || [ "$a" = S ]; then
    read -r -p "IP:porta mostrati accanto al codice: " a
    read -r -p "Codice a 6 cifre: " c
    adb pair "$a" "$c" || die "associazione non riuscita"
    read -r -p "IP:porta della schermata principale di Debug wireless: " a
  else
    read -r -p "Indirizzo IP del proiettore (es. 192.168.1.50): " a
  fi
  case "$a" in *:*) ;; *) a="$a:5555" ;; esac
  adb connect "$a"
  echo "Se sul proiettore compare una richiesta, scegli Consenti sempre."
  read -r -p "Poi premi Invio qui. "
  echo "$a" > "$TARGET_FILE"
  need_target
  echo "Collegato."
}

info() {
  need_target
  {
    echo "== Dispositivo"
    for p in ro.product.manufacturer ro.product.model ro.build.version.release \
             ro.build.version.sdk ro.board.platform; do echo "$p=$(sh_ getprop $p)"; done
    echo "== Memoria";      sh_ cat /proc/meminfo | head -3
    echo "== Spazio";       sh_ df -h /data
    echo "== Uso memoria";  sh_ dumpsys meminfo | head -45
    echo "== App attive";   sh_ pm list packages -e | sort
    echo "== App spente";   sh_ pm list packages -d | sort
  } > info.txt
  head -11 info.txt
  echo "Salvato in info.txt: mandalo a Claude."
}

installa() {
  need_target
  adb -s "$TARGET" install -r home-semplice.apk || die "installazione non riuscita"
  sh_ am start -n "$HOME_ACT"
  echo "La nuova schermata e' aperta sul proiettore. Prova le app, poi: ./proiettore.sh home"
}

home() {
  local p
  need_target
  sh_ pm path "$PKG" | grep -q package: || die "prima esegui: ./proiettore.sh installa"
  sh_ cmd package set-home-activity "$HOME_ACT"
  if home_is_ours; then echo "Fatto: il tasto Home apre la nuova schermata."; return; fi
  echo "Google TV riprende il tasto Home: per evitarlo va disattivata la sua schermata iniziale."
  echo "Si annulla con: ./proiettore.sh ripristina"
  ask "La disattivo?" || return
  for p in $STOCK; do sh_ pm disable-user --user 0 "$p"; done
  sh_ cmd package set-home-activity "$HOME_ACT"
  if home_is_ours; then
    echo "Fatto: il tasto Home apre la nuova schermata."
  else
    echo "Non ha funzionato: rimetto tutto com'era."
    restore
    exit 1
  fi
}

ripristina() {
  need_target
  restore
  adb -s "$TARGET" uninstall "$PKG"
  sh_ input keyevent KEYCODE_HOME
  echo "Schermata originale ripristinata."
}

command -v adb >/dev/null || die "manca adb. Installalo con: brew install --cask android-platform-tools"
case "${1:-}" in
  collega|info|installa|home|ripristina) "$1" ;;
  *) echo "Uso: ./proiettore.sh collega | info | installa | home | ripristina"; exit 1 ;;
esac
