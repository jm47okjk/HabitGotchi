<div align="center">

# HabitGotchi

**Aplicação Android nativa de acompanhamento de hábitos diários com gamificação baseada numa mascote virtual.**

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2024%E2%80%9337-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-9.5.3-02303A?style=for-the-badge&logo=gradle&logoColor=white)
![Tests](https://img.shields.io/badge/Unit%20Tests-11%2F11%20Passed-success?style=for-the-badge)

*Projeto desenvolvido no âmbito da Prova de Aptidão Profissional (PAP) — Curso Profissional Técnico de Informática de Gestão*

[Visão Geral](#visão-geral) • [Capturas de Ecrã](#capturas-de-ecrã) • [Funcionalidades](#funcionalidades) • [Stack Técnica](#stack-técnica) • [Arquitetura](#arquitetura--fluxo-de-dados) • [Gamificação & Loja](#sistema-de-gamificação--loja) • [Testes](#testes--validação) • [Como Executar](#como-executar)

</div>

---

## Visão Geral

O **HabitGotchi** transforma rotinas saudáveis — **hidratação**, **treino diário** e **passos** — num ciclo visual de cuidado a uma mascote virtual. À medida que o utilizador cumpre as metas do dia (através de interação direta, leitura real do sensor de passos ou simulação para emulador/demonstração), a mascote reage dinamicamente, alterando a expressão, a mensagem no quarto e a cor do indicador de estado.

Todo o progresso é persistido localmente em `SharedPreferences`, com reposição automática dos hábitos à mudança de dia e manutenção permanente de nível, XP, moedas e itens desbloqueados.

---

## Capturas de Ecrã

### Estados de Humor (`PetState`)

| `NEEDY` (< 33%) | `NEUTRAL` (≥ 33% e < 66%) | `HAPPY` (≥ 66%) |
| :---: | :---: | :---: |
| <img src="prints/01_needy.png" width="230" alt="Estado NEEDY"> | <img src="prints/02_normal.png" width="230" alt="Estado NEUTRAL"> | <img src="prints/03_happy.png" width="230" alt="Estado HAPPY"> |
| *"O teu HabitGotchi precisa dos teus cuidados!"* | *"O teu HabitGotchi está normal."* | *"O teu HabitGotchi está radiante!"* |

### Loja & Personalização

| Loja — Skins | Loja — Fundos de Quarto | Personalizado (Mago + Estação Espacial) |
| :---: | :---: | :---: |
| <img src="prints/04_shop_skins.png" width="230" alt="Loja de Skins"> | <img src="prints/05_shop_backgrounds.png" width="230" alt="Loja de Fundos"> | <img src="prints/06_custom_room.png" width="230" alt="Quarto Personalizado"> |

---

## Funcionalidades

- **Painel de Progresso & Chips em Tempo Real** — Badge de nível, barra de XP (`%d / 100 XP`), saldo de moedas, atalho para a loja e chips compactos com o resumo diário de água, treino e passos.
- **Palco Animado da Mascote** — Quarto dinâmico em `ConstraintLayout` com animações contínuas de flutuação (`ObjectAnimator`) e animação de celebração (escala + salto vertical) sempre que uma ação é concluída.
- **Sistema de Humor Dinâmico (`PetState`)** — Calculado através da média aritmética normalizada dos três hábitos diários:
  - `HAPPY` (≥ 66%): *"O teu HabitGotchi está radiante!"*
  - `NEUTRAL` (≥ 33% e < 66%): *"O teu HabitGotchi está normal."*
  - `NEEDY` (< 33%): *"O teu HabitGotchi precisa dos teus cuidados!"*
- **Sensor de Passos Real + Simulador** — Integração com `Sensor.TYPE_STEP_COUNTER` e gestão da permissão `ACTIVITY_RECOGNITION` (Android 10+ / API 29+), com cálculo de baseline diária, recuperação após reinício do dispositivo e botão `+500 Passos (Simular)` compatível com o sensor físico.
- **Economia e Gamificação** — Sistema de XP, níveis e moedas com proteção contra repetição de recompensas diárias no treino (`workoutRewardClaimedToday`) e recompensas por marcos de 1000 passos.
- **Loja de Personalização** — Separadores de **Skins** e **Fundos de Quarto** renderizados em `RecyclerView`, com compra, desbloqueio persistente e equipamento imediato ao regressar ao ecrã principal.
- **Reposição Diária Automática** — Deteta mudança de data (`yyyy-MM-dd`) para reiniciar hábitos e baseline do sensor, preservando progresso permanente e coleções compradas.

---

## Stack Técnica

| Camada | Tecnologia |
| :--- | :--- |
| **Linguagem** | Kotlin `2.2.10` (JVM Target 11) |
| **Build** | Android Gradle Plugin `9.5.3` |
| **UI & Layout** | Android Views (XML), `ConstraintLayout 2.2.1`, `MaterialCardView`, `RecyclerView 1.4.0`, `TabLayout`, Material Design Components `1.12.0` (Tema escuro `NoActionBar`) |
| **Reatividade** | `kotlinx.coroutines` com `StateFlow` (`lifecycleScope` + `repeatOnLifecycle`) |
| **Persistência** | `SharedPreferences` privadas (`habitgotchi_prefs`, 15 chaves) |
| **Hardware** | `SensorManager` + `Sensor.TYPE_STEP_COUNTER` |
| **Compatibilidade** | `minSdk 24` (Android 7.0) • `targetSdk 37` |
| **Application ID** | `com.jm47.habitgotchi` |

> **Nota técnica:** O ficheiro `app/build.gradle.kts` mantém dependências pré-configuradas do template (Compose, Room, Retrofit, CameraX, DataStore, Location, Navigation 3) e ficheiros padrão em `ui/theme/`, mas a aplicação funcional em execução utiliza exclusivamente **Android Views + ConstraintLayout + MDC + SharedPreferences**.

---

## Arquitetura & Fluxo de Dados

```text
Interação do Utilizador (+250 ml / Treino / +500 Passos) OU Evento Hardware (TYPE_STEP_COUNTER)
                                         │
                                         ▼
           StepSensorManager / MainActivity / ShopActivity
                                         │
                                         ▼
                    PreferencesManager (SharedPreferences)
                          │                        │
                          ▼                        ▼
        _stepCountFlow.value = steps    _updateFlow.value = System.currentTimeMillis()
                          │                        │
                          └──────────┬─────────────┘
                                     ▼
                         MainActivity.observeData()
                                     │
                                     ▼
           MainActivity.updateUi() (cabeçalho, chips, quarto, humor e cartões)
```

---

## Estrutura do Projeto

```text
HabitGotchi/
├── prints/                               # Capturas de ecrã utilizadas neste README
├── app/src/
│   ├── main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/jm47/habitgotchi/
│   │   │   ├── MainActivity.kt           # Ecrã principal (3 zonas, animações, permissões)
│   │   │   ├── data/
│   │   │   │   └── PreferencesManager.kt # Persistência, economia, loja e auto-reset diário
│   │   │   ├── model/
│   │   │   │   ├── Habit.kt              # Cálculo de rácios parciais, progresso global e humor
│   │   │   │   ├── PetState.kt           # Estados HAPPY, NEUTRAL, NEEDY e limiares
│   │   │   │   └── ShopItem.kt           # Catálogo de skins e fundos de quarto
│   │   │   ├── sensors/
│   │   │   │   └── StepSensorManager.kt  # TYPE_STEP_COUNTER, baseline e simulação (+500)
│   │   │   └── ui/
│   │   │       ├── ShopActivity.kt       # Loja (separadores Skins / Fundos e saldo)
│   │   │       └── ShopAdapter.kt        # RecyclerView.Adapter dos artigos da loja
│   │   └── res/
│   │       ├── drawable/                 # 12 vetores de mascotes, 4 quartos, ícones e shapes
│   │       ├── layout/                   # activity_main.xml, activity_shop.xml, item_shop.xml
│   │       └── values/                   # colors.xml, strings.xml (PT-PT), themes.xml
│   └── test/java/com/jm47/habitgotchi/
│       ├── HabitModelTest.kt             # 3 testes unitários
│       ├── PreferencesManagerTest.kt     # 7 testes unitários
│       └── ExampleUnitTest.kt            # 1 teste unitário base
```

---

## Sistema de Gamificação & Loja

### Recompensas Diárias

| Ação | XP | Moedas | Regra / Proteção |
| :--- | :---: | :---: | :--- |
| **Beber Água** (`+250 ml`) | `+10` | `+5` | Atribuído sempre que `additionalMl > 0` (permite ultrapassar os 2000 ml). |
| **Concluir Treino** | `+30` | `+15` | Limitado a 1× por dia via `workoutRewardClaimedToday`. |
| **Passos** (sensor ou `+500`) | `+15` / marco | `+10` / marco | Por cada marco completo de 1000 passos ultrapassado. |
| **Subida de Nível** | `totalXp % 100` | `+25` / nível | Bónus automático a cada 100 XP acumulados. |

*Valores iniciais: Nível 1, `0 XP`, `50 Moedas`, metas padrão de `2000 ml` e `10000 passos`.*

### Catálogo da Loja

| Categoria | ID | Nome | Preço |
| :--- | :--- | :--- | :---: |
| Skin | `skin_default` | Gato Clássico | Grátis |
| Skin | `skin_ninja` | Bichinho Ninja | 150 Moedas |
| Skin | `skin_wizard` | Mago Mágico | 250 Moedas |
| Skin | `skin_robot` | Robô Futurista | 350 Moedas |
| Fundo | `bg_default` | Quarto Padrão | Grátis |
| Fundo | `bg_cozy` | Quarto Aconchegante | 100 Moedas |
| Fundo | `bg_starry` | Estação Espacial | 200 Moedas |
| Fundo | `bg_nature` | Quarto Natureza | 300 Moedas |

---

## Testes & Validação

Todos os **11 testes unitários** passam com `FakeSharedPreferences` para isolar a persistência do framework Android:

```bash
./gradlew :app:testDebugUnitTest
```

- **Resultados:** `11 passed, 0 skipped, 0 failed`
  - `HabitModelTest.kt` (3): estados `PetState`, rácios/média global de `Habit` e catálogo padrão.
  - `PreferencesManagerTest.kt` (7): defaults, subida de nível, registo de hábitos, compras na loja, reset diário, proteção de recompensa única no treino e marcos de passos.
  - `ExampleUnitTest.kt` (1): teste base.
- **Dispositivo físico validado:** Samsung `SM-S948B` (`:app:assembleDebug`), com zero exceções no Logcat, leitura real do sensor de passos, transições de humor, subidas de nível e compras na loja.

---

## Como Executar

1. Clonar o repositório:
   ```bash
   git clone [https://github.com/jm47okjk/HabitGotchi.git](https://github.com/jm47okjk/HabitGotchi.git)
   ```
2. Abrir a pasta no **Android Studio** e aguardar a sincronização do Gradle.
3. Selecionar um emulador ou dispositivo físico com **API 24+**.
4. Executar (`Run 'app'`) — em Android 10+ (API 29+), aceitar a permissão de atividade física para ativar o contador real de passos (ou usar o botão `+500 Passos (Simular)`).

---

## Melhorias Futuras

- [ ] Diferenciar visualmente o botão desativado `EQUIPADO` na loja usando `@color/disabled_btn`.
- [ ] Remover dependências e ficheiros não utilizados do template Compose (`ui/theme/`, Room, Retrofit, CameraX) em `app/build.gradle.kts` para reduzir o tamanho do APK.
- [ ] Adicionar testes instrumentados de UI com Espresso em `ExampleInstrumentedTest.kt`.
- [ ] Permitir personalizar as metas diárias de água e passos nas definições.
- [ ] Integração futura da mascote em hardware **ESP32**.

---

## Autor

Desenvolvido por **João Miguel Marona** (`jm47` / `jm47okjk`).