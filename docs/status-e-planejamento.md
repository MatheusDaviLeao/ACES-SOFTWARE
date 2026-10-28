# ACES — status de desenvolvimento e planejamento

> Documento consolidado em 28/10/2026 a partir do contexto do projeto e do trabalho realizado no repositório. “Concluído” significa implementado e validado localmente; não representa validação de hardware, calibração acústica ou aceite acadêmico final.

## 1. Visão do produto

O ACES é um protótipo acadêmico de monitoramento acústico para apoiar a consulta e a gestão de informações sobre estabelecimentos. O fluxo arquitetural planejado é:

```text
Microfone ECM8000 → interface UM2 → USB host/FPGA → ESP32 → backend Java
  → processamento PCM, RMS, pico, FFT e bandas → PostgreSQL → API REST
  → portal React e, posteriormente, aplicativo Expo
```

O sistema apresenta métricas digitais e seu contexto. Ele **não** diagnostica TEA, certifica acessibilidade, mede dB SPL sem calibração validada nem classifica um local como universalmente adequado.

## 2. Estado atual — Sprint 1

### Infraestrutura e monorepo — concluído

- Monorepo npm com `apps/web`, reserva para `apps/mobile` e `packages/shared`.
- Backend Maven em `backend`, configurado para Java 21 e Spring Boot.
- PostgreSQL 17 em Docker Compose.
- Ambiente completo em containers: PostgreSQL, backend e portal web sobem com `docker compose up --build`.
- Portal disponível em `http://localhost:5173`; backend publicado em `http://localhost:8080`; PostgreSQL publicado na porta local `5433`.
- `.gitignore`, README, documentação e Dockerfiles incluídos.

### Frontend — concluído para a demonstração

- React + TypeScript + Vite.
- React Router, TanStack Query e Recharts instalados e usados.
- Página inicial com teste de conexão para `/api/health`.
- Dashboard em `/dashboard` que:
  - configura frequência, amplitude, duração, variação, eventos e tom de uma sessão sintética;
  - busca suas métricas pela API;
  - mostra estado, taxa de amostragem, RMS, pico, variação, faixa energética e qualidade;
  - mostra gráfico temporal de RMS/pico, gráfico de potência por bandas e indicadores experimentais de eventos, tonalidade e atividade;
  - declara explicitamente `synthetic`, `calibrated: false` e dBFS.
- Contratos TypeScript compartilhados em `packages/shared`.

### Backend, banco e API — concluído para a demonstração

- `GET /api/health` responde o estado básico do backend.
- Entidades JPA mínimas implementadas:
  - `Establishment`;
  - `Device`;
  - `MeasurementSession`;
  - `AcousticWindow`.
- Repositórios Spring Data JPA e teste de escrita/leitura implementados.
- Persistência de métricas e metadados, sem retenção automática de PCM bruto nem FFT completa.
- Índice de unicidade por sessão e sequência de janela.
- Perfis Spring:
  - `dev`: PostgreSQL local;
  - `test`: H2 em memória.
- Rotas demonstrativas:

| Método | Rota | Estado |
| --- | --- | --- |
| `GET` | `/api/health` | Implementada |
| `POST` | `/api/dev/demo/sessions` | Implementada somente no perfil `dev` |
| `POST` | `/api/ingestion/sessions` | Implementada para dispositivo já cadastrado |
| `POST` | `/api/ingestion/sessions/{id}/windows` | Implementada para PCM Base64 sequencial |
| `POST` | `/api/ingestion/sessions/{id}/complete` | Implementada |
| `GET` | `/api/sessions/{sessionId}/measurements` | Implementada |

O endpoint de demonstração não é o protocolo ESP32–backend. A entrada HTTP inicial de PCM já existe, mas ainda requer autenticação, provisionamento de dispositivos, checksum e validação com o hardware.

### Processamento de áudio — concluído para o MVP simulado

- Formato operacional do simulador e contrato inicial: PCM com sinal, 16-bit, little-endian, mono, 48 kHz.
- Decodificador PCM 16-bit little-endian e normalização para `[-1.0, 1.0)`.
- Gerador de senoide determinístico para fixture/teste.
- RMS, pico e conversão para dBFS.
- Silêncio digital retorna dBFS `null`, e não falso `0 dBFS`.
- FFT unilateral usando JTransforms.
- Remoção de offset DC, janela Hann e normalização documentada.
- Potência por bandas: 20–250 Hz, 250–2000 Hz, 2000–8000 Hz e 8000–20000 Hz, limitada por Nyquist.
- Pipeline de ingestão PCM Base64 com validação de tamanho, formato, sessão ativa e sequência contínua.
- Variação `P90 − P10`, frequência dominante, eventos abruptos, tonalidade persistente e períodos de atividade calculados como indicadores experimentais.
- Picos espectrais locais persistidos por janela para identificar simultaneamente o tom predominante e tons adicionais; são avaliados até cinco picos por janela.
- Esquema versionado com Flyway: V1 estabelece o esquema inicial e V2 compatibiliza as colunas de análise do dashboard em bancos existentes.

### Testes e validações executadas — concluído

- `npm run build:web` aprovado.
- `npm run lint` aprovado.
- `cd backend && ./mvnw test` aprovado com Java 21.
- Docker Compose validado e executado com os três serviços.
- Chamada real ao simulador validada via proxy web, retornando uma senoide de 1 kHz/0,5 com aproximadamente:
  - RMS `0,353553` e `-9,03 dBFS`;
  - pico `0,5` e `-6,02 dBFS`;
  - potência `0,125` na banda de 250–2000 Hz.

## 3. Como executar a demonstração atual

```bash
docker compose up --build
```

Abrir `http://localhost:5173/dashboard` e selecionar **Gerar sessão sintética**.

Para encerrar mantendo o volume do PostgreSQL:

```bash
docker compose down
```

## 4. Pendências e riscos conhecidos

| Tema | Estado atual | Próxima ação |
| --- | --- | --- |
| UM2/USB host | Sem comprovação de streaming contínuo | Validar compatibilidade e capturar uma amostra real. |
| Formato real de aquisição | 48 kHz e 16-bit definidos para o contrato; mono/little-endian ainda devem ser confirmados no hardware | Registrar captura e metadados reais. |
| FPGA–ESP32 | Transporte e vazão não definidos | Escolher enlace, formato de frame, sequência e política de perda. |
| ESP32–backend | Entrada HTTP por blocos PCM implementada, sem integração física | Medir vazão/latência, acrescentar checksum/autenticação e decidir se streaming é necessário. |
| Calibração | Nenhuma calibração metrológica | Manter dBFS; não chamar resultados de dB SPL/dB(A). |
| Segurança | Não há autenticação/autorização | Não expor rotas administrativas em ambiente público. |
| Persistência de produção | Flyway aplicado; Hibernate usa `ddl-auto=validate` nos perfis atuais | Criar novas versões de migração e definir credenciais, backups e perfil de produção antes de implantar. |
| FPGA e FFT | Decisão confirmada: a FPGA encaminha PCM e o backend calcula FFT/bandas | Registrar e reconciliar com a disciplina a divergência da especificação anterior, que previa processamento central na FPGA. |

## 5. Planejamento das próximas semanas

### Semana 2 — aquisição e contrato de ingestão

Objetivo: sair da fonte puramente sintética e reduzir as incertezas da cadeia de hardware.

1. Verificar USB host, interface UM2 e recepção de fluxo de áudio.
2. Registrar evidências do formato efetivo: taxa, bits, canais, endian, blocos e timestamps.
3. Definir o transporte FPGA–ESP32 e medir vazão/latência.
4. Escolher e documentar o protocolo ESP32–backend.
5. Criar contrato de frame de ingestão: identificador de dispositivo/sessão, sequência, timestamp, formato, payload, checksum e flags de qualidade.
6. Implementar uma entrada de ingestão separada do simulador, com validação de tamanho, sequência, duplicação e perda.
7. Manter fixtures PCM instrumentadas caso a integração física bloqueie a equipe.

Entregável esperado: um bloco PCM real ou fixture equivalente percorre a entrada de ingestão até o processamento, com qualidade e limitações registradas.

### Semana 3 — dashboard e domínio de produto

Objetivo: evoluir da sessão demonstrativa para o primeiro fluxo de gestão e histórico.

1. Criar APIs para estabelecimento, dispositivo e sessões, com DTOs e validação.
2. Evoluir o dashboard para múltiplas janelas por sessão e série temporal real.
3. Adicionar filtros por período, última atualização, estado de sessão e ausência de dados.
4. Exibir espectro/bandas com timestamps e parâmetros de análise.
5. Implementar variabilidade proposta (`P90 - P10`) com definição explícita do intervalo.
6. Prototipar detecção de eventos abruptos como regra experimental, não como limite clínico.
7. Criar índices de consulta e novas migrações Flyway antes de ampliar dados persistidos.
8. Melhorar estados de carregamento, erro, dados desatualizados e acessibilidade do portal.

Entregável esperado: dashboard navegável de uma sessão com histórico persistido, bandas, estado e limitações explícitas.

### Semana 4 — integração ponta a ponta e consulta pública

Objetivo: demonstrar o fluxo completo e preparar os clientes públicos.

1. Integrar a cadeia hardware → backend quando disponível e testar falhas de conexão/perdas.
2. Criar consulta pública de estabelecimentos e página de detalhes, sem prometer acessibilidade universal.
3. Iniciar o projeto Expo/React Native reutilizando `packages/shared` e os contratos da API.
4. Validar consistência entre portal web e futuro cliente móvel.
5. Aplicar autenticação/autorização mínima antes de expor gestão em rede pública.
6. Executar testes de carga/erro básicos, documentação de API e roteiro de demonstração.
7. Planejar qualquer avaliação extensionista somente com consentimento informado e sem coleta desnecessária de dados pessoais.

Entregável esperado: demonstração integrada, consulta pública inicial e plano claro para o cliente Expo.

## 6. Definição de pronto da Sprint 1

A Sprint 1 pode ser considerada pronta quando a equipe confirmar os itens abaixo no próprio ambiente:

- [x] Docker sobe PostgreSQL, backend e portal web.
- [x] O backend responde em `/api/health`.
- [x] Há teste JPA de escrita/leitura.
- [x] Há processamento PCM, RMS, pico, dBFS, FFT e bandas com testes automatizados.
- [x] Há rota sintética que persiste métricas e identifica a fonte como sintética.
- [x] O React consome a API e apresenta gráficos iniciais.
- [x] Há documentação da stack, execução, contratos e pendências.
- [x] FFT definida para o backend, que recebe PCM da aquisição.
- [ ] A equipe registra a reconciliação dessa decisão com a especificação acadêmica anterior.
- [ ] A equipe registra evidência física de aquisição da cadeia UM2/USB host/FPGA/ESP32.

Os dois últimos itens são riscos de integração e de requisito acadêmico, não bloqueiam a demonstração de software da Sprint 1, mas devem ser tratados na Semana 2.
