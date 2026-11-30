# Proteção de branches — configuração administrativa no GitHub

Esta configuração precisa ser feita nas Settings do repositório por um administrador. O workflow não consegue ativar branch protection por conta própria.

## Regra recomendada para `develop`

1. Abra **Settings → Branches → Add branch protection rule** (ou Rulesets, conforme a interface).
2. Defina o padrão `develop`.
3. Ative **Require a pull request before merging** e exija pelo menos uma aprovação de revisão por outro integrante.
4. Ative **Require status checks to pass before merging**.
5. Selecione os quatro checks do workflow: `Build, test and SonarQube quality gate`, `Frontend build and unit tests`, `Docker Compose configuration` e `Docker Compose end-to-end smoke test`.
6. Ative **Require branches to be up to date before merging**.
7. Bloqueie force-push e exclusão da branch.
8. Considere exigir resolução de conversas antes do merge.

## Verificação

Abra um PR de teste ou use um PR existente. A aba **Checks** deve mostrar os quatro jobs. Com branch protection ativa, o botão de merge deve permanecer bloqueado quando algum check obrigatório estiver pendente ou falhar.

> Esta documentação é uma instrução operacional. Ela não prova que a regra já foi ativada; a ativação e a captura de evidência devem ser feitas por um administrador do repositório.
