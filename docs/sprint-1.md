# Sprint 1 — estado e execução

## Stack implementada

- Web: React, TypeScript, Vite, React Router, TanStack Query e Recharts.
- Backend: Java 21, Spring Boot, Maven, Spring Data JPA, Validation e JTransforms.
- Dados locais: PostgreSQL 17 pelo Docker Compose; H2 em memória nos testes.

## Arquitetura demonstrável

```text
Gerador de senoide (fixture)
  → PCM/DSP Java (RMS, pico, FFT, bandas)
  → PostgreSQL (sessão e janela acústica)
  → API REST (ingestão PCM e consulta)
  → React dashboard (série temporal e bandas)
```

O processamento não depende de REST ou da rede de aquisição. O simulador representa a fonte de dados da Sprint 1, mas agora o sinal sintético também é serializado como PCM e percorre a mesma pipeline de ingestão da API.

## Execução local

Em terminais separados:

```bash
docker compose up -d
cd backend && ./mvnw spring-boot:run
npm run dev:web
```

Para iniciar tudo em um único terminal com containers, use `docker compose up --build` e abra `http://localhost:5173/dashboard`.

Abra o endereço do Vite e acesse `/dashboard`. O botão **Gerar sessão sintética** chama `POST /api/dev/demo/sessions`; seus parâmetros permitem variar frequência, amplitude, duração, janelas, eventos e tom adicional. A página consulta `GET /api/sessions/{id}/measurements` e mostra RMS, pico, variação, bandas e indicadores experimentais.

## Verificação

```bash
cd backend && ./mvnw test
npm run build:web
```

Os testes cobrem persistência JPA, PCM signed 16-bit little-endian, senoide de 1 kHz/0,5, RMS/pico, silêncio digital, FFT e energia por bandas.

## Pendências de hardware

- Validar compatibilidade do USB host com o fluxo USB Audio da UM2.
- Confirmar formato efetivo além da configuração alvo já assumida (canais, formato e taxa efetivamente entregues).
- Definir transporte FPGA–ESP32 e ESP32–backend, vazão, ordenação, perdas e retransmissão.
- Validar com a disciplina a decisão de executar FFT no backend, pois a especificação acadêmica anterior colocava processamento central na FPGA.
- Não há calibração metrológica: valores são dBFS, nunca dB SPL ou dB(A).
