# Guia de Identidade Visual e Uso da Marca — Nova Roupa

Este documento define o sistema de identidade visual da **Nova Roupa**, estabelecendo regras para logotipos, ícones, cores, tipografia e boas práticas de aplicação em interfaces digitais e materiais de comunicação.

---

## 1. Conceito da Marca

A **Nova Roupa** é um marketplace circular focado na destinação nobre e reaproveitamento de retalhos têxteis por quilo entre confecções, indústrias, ateliês artesanais e designers independentes.

### Metáforas Visuais do Símbolo
1. **O Entrelaçamento Circular**: Duas curvas dinâmicas contínuas que se encontram, simbolizando os fios de urdume e trama do tecido e o ciclo fechado da economia circular têxtil.
2. **Pesponto / Ponto de União**: A linha tracejada em pesponto central e os pontos nodais representam a agulha, a costura e o artesanato que transformam retalhos industriais em novos produtos de alto valor agregado.
3. **Solidez e Autenticidade**: Formato de base com cantos arredondados orgânicos (raio suave), transmitindo confiança, profissionalismo e afeto artesanal sem cair em clichês ecológicos genéricos (folhas ou setas de lixo).

---

## 2. Paleta de Cores Institucionais

| Nome da Cor | Hexadecimal | Papel no Sistema Visual |
|---|---|---|
| **Índigo Têxtil** | `#1B3B5A` | Cor primária institucional — confere peso, seriedade técnica e ancoragem da marca. |
| **Índigo Profundo** | `#122940` | Variação de alto contraste para interações, hover e cabeçalhos escuros. |
| **Algodão Cru** | `#F6F5F2` | Fundo principal da interface — acabamento mineral quente, evitando o branco ofuscante. |
| **Terracota Artesanal** | `#E59866` | Cor secundária de destaque — remete à argila, tinturaria natural, fios de pesponto e energia criativa. |
| **Terracota Suave** | `#F0B286` | Destaque calibrado para fundos escuros e alto contraste em modo escuro. |
| **Grafite Mineral** | `#15171A` | Cor de texto e leitura com contraste ideal WCAG 2.1 AAA. |
| **Linho Suave** | `#ECEAE4` | Superfícies secundárias, cartões neutros e divisórias. |
| **Verde Oliva Têxtil** | `#1E5A3E` | Indicador semântico de sucesso, economia circular e impacto ecológico positivo. |

---

## 3. Arquivos e Versões do Logotipo

Todos os ativos foram construídos em SVG vetorial limpo, independente de resolução, editável e altamente performático:

| Arquivo | Localização | Descrição e Aplicação |
|---|---|---|
| `logo-horizontal.svg` | `public/assets/brand/` | **Versão Principal**: Logotipo horizontal com símbolo integrado + tipografia bicolor para aplicação em fundos claros. |
| `logo-horizontal-light.svg` | `public/assets/brand/` | **Versão Fundos Escuros**: Logotipo horizontal calibrado em tons claros (Algodão Cru + Terracota Suave) para rodapés e hero escuros. |
| `logo-monochrome.svg` | `public/assets/brand/` | **Versão Monocromática**: Para impressões em preto e branco, carimbos, selos fiscais e etiquetas. |
| `logo-icon.svg` | `public/assets/brand/` | **Símbolo / Brand Icon**: Ícone quadrado (40x40) para avatares, perfis de redes sociais e app icon. |
| `favicon.svg` | `public/` | **Favicon Vetorial Moderno**: Otimizado para navegadores desktop e mobile em alta densidade (retina). |

---

## 4. Tipografia Institucional

1. **Display & Títulos**: `Bricolage Grotesque` (pesos 600 e 700)
   - Tipografia contemporânea com personalidade marcante, curvas expressivas e excelente legibilidade em títulos e na própria marca.
2. **Corpo de Texto & UI**: `DM Sans` (pesos 400, 500, 600 e 700)
   - Tipografia geométrica humanista para máxima clareza em dados numéricos, formulários, tabelas e valores por quilo.

---

## 5. Regras de Aplicação e Boas Práticas

- **Área de Não Interferência**: Mantenha um espaçamento mínimo equivalente à metade da altura do símbolo em torno do logotipo.
- **Tamanho Mínimo**:
  - Logo horizontal: Largura mínima de `120px` em telas digitais.
  - Símbolo isolado / Favicon: Mínimo de `24px` em interfaces.
- **Proibições**:
  - Não distorcer as proporções (altura vs largura).
  - Não aplicar sombras pesadas ou gradientes artificiais sobre as linhas do símbolo.
  - Não substituir as cores oficiais por combinações de baixo contraste.
