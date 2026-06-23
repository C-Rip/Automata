#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT="$ROOT/out"
SRC="$ROOT/src"

MISSING_PACKAGES=()

require_command() {
  local command_name="$1"
  local package_name="$2"

  if command -v "$command_name" >/dev/null 2>&1; then
    return 0
  fi

  local already_listed=false
  for pkg in "${MISSING_PACKAGES[@]:-}"; do
    if [ "$pkg" = "$package_name" ]; then
      already_listed=true
      break
    fi
  done

  if [ "$already_listed" = false ]; then
    MISSING_PACKAGES+=("$package_name")
  fi

  echo "[Automata] Falta: $command_name (paquete: $package_name)"
}

install_missing_packages() {
  if [ "${#MISSING_PACKAGES[@]}" -eq 0 ]; then
    return 0
  fi

  if ! command -v apt-get >/dev/null 2>&1; then
    echo "Error: no se encontro apt-get. Instala manualmente: ${MISSING_PACKAGES[*]}" >&2
    exit 1
  fi

  echo "[Automata] Instalando dependencias faltantes: ${MISSING_PACKAGES[*]}"

  if ! sudo apt-get update; then
    echo "Error: no se pudo actualizar la lista de paquetes (apt-get update)." >&2
    exit 1
  fi

  if ! sudo apt-get install -y "${MISSING_PACKAGES[@]}"; then
    echo "Error: no se pudieron instalar las dependencias." >&2
    exit 1
  fi

  echo "[Automata] Dependencias instaladas correctamente."
}

verify_dependencies() {
  MISSING_PACKAGES=()

  echo "[Automata] Verificando dependencias del proyecto..."

  require_command "javac" "default-jdk"
  require_command "java" "default-jdk"
  require_command "xdotool" "xdotool"
  require_command "xdg-settings" "xdg-utils"
  require_command "xdg-open" "xdg-utils"
  require_command "xprop" "x11-utils"

  if [ "${#MISSING_PACKAGES[@]}" -gt 0 ]; then
    install_missing_packages
    MISSING_PACKAGES=()

    require_command "javac" "default-jdk"
    require_command "java" "default-jdk"
    require_command "xdotool" "xdotool"
    require_command "xdg-settings" "xdg-utils"
    require_command "xdg-open" "xdg-utils"
    require_command "xprop" "x11-utils"
  fi

  if [ "${#MISSING_PACKAGES[@]}" -gt 0 ]; then
    echo "Error: siguen faltando dependencias tras la instalacion." >&2
    echo "Instala manualmente: sudo apt install default-jdk xdotool xdg-utils x11-utils" >&2
    exit 1
  fi

  echo "[Automata] Todas las dependencias estan disponibles."
}

verify_dependencies

mkdir -p "$OUT"

mapfile -t JAVA_FILES < <(find "$SRC" -name '*.java' | sort)

if [ "${#JAVA_FILES[@]}" -eq 0 ]; then
  echo "Error: no se encontraron archivos .java en $SRC" >&2
  exit 1
fi

echo "Compilando Automata..."
javac -d "$OUT" "${JAVA_FILES[@]}"

echo "Ejecutando Automata..."
java -cp "$OUT" automata.AutomataApp "$@"
