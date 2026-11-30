#!/usr/bin/env bash
set -euo pipefail

EXPECTED_REMOTE_FRAGMENT="Joao-R44/roupa-nova"
BRANCH="feature/62-67-73-joao-vitor"

ROOT="$(git rev-parse --show-toplevel 2>/dev/null)" || {
  echo "ERRO: execute este script dentro de um clone Git do repositório." >&2
  exit 1
}
cd "$ROOT"

REMOTE_URL="$(git remote get-url origin 2>/dev/null || true)"
if [[ "$REMOTE_URL" != *"$EXPECTED_REMOTE_FRAGMENT"* ]]; then
  echo "ERRO: o remote origin não parece ser o repositório esperado ($EXPECTED_REMOTE_FRAGMENT)." >&2
  echo "Remote encontrado: ${REMOTE_URL:-<ausente>}" >&2
  exit 1
fi

CURRENT_BRANCH="$(git branch --show-current)"
if [[ "$CURRENT_BRANCH" != "$BRANCH" ]]; then
  echo "ERRO: crie primeiro a branch $BRANCH a partir de develop." >&2
  echo "Branch atual: ${CURRENT_BRANCH:-<detached HEAD>}" >&2
  exit 1
fi

if ! git diff --cached --quiet; then
  echo "ERRO: há alterações já staged. Faça commit ou retire-as do stage antes de continuar." >&2
  exit 1
fi

if [[ -z "$(git config user.name || true)" || -z "$(git config user.email || true)" ]]; then
  echo "ERRO: configure sua identidade Git antes de commitar:" >&2
  echo '  git config user.name "João Vitor Gonçalves Ribeiro"' >&2
  echo '  git config user.email "SEU_EMAIL_DO_GITHUB"' >&2
  exit 1
fi

# Só cria commits quando existem alterações nos arquivos específicos de cada issue.
stage_and_commit() {
  local message="$1"
  shift
  git add -- "$@"
  if git diff --cached --quiet; then
    echo "Sem alterações staged para: $message"
    return
  fi
  git commit -m "$message"
}

stage_and_commit \
  "ci: add Angular build and tests to GitHub Actions (#46, #62)" \
  .github/workflows/ci.yml

stage_and_commit \
  "feat(devops): integrate Angular Nginx with Spring Compose (#51, #67)" \
  compose.yaml frontend/Dockerfile frontend/nginx.conf \
  frontend/src/environments/environment.ts \
  frontend/src/environments/environment.development.ts \
  docs/ARQUITETURA.md

stage_and_commit \
  "docs(architecture): add C4 container diagram to README (#57, #73)" \
  README.md ENTREGA_JOAO_VITOR.md docs/ENTREGA_JOAO_VITOR.md docs/ROTEIRO_APRESENTACAO.md \
  frontend/README.md scripts/commit-entrega-joao-vitor.sh

echo
echo "Commits locais criados. Revise antes de publicar:"
git --no-pager log -3 --oneline

echo
echo "Para publicar: git push -u origin $BRANCH"
echo "Depois, abra um Pull Request de $BRANCH para develop."
