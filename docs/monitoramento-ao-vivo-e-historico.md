# Monitoramento ao vivo e histórico acústico

## Fluxos separados

- **Ao vivo** (`/dashboard/locais/{id}/ao-vivo`): acompanha a sessão ativa, atualiza a cada cinco segundos e consulta somente uma janela recente de até dois minutos por padrão.
- **Histórico** (`/dashboard/locais/{id}/historico`): não atualiza automaticamente. Permite consultar 10 min, 30 min, 1 h, 6 h, 24 h ou 7 dias e usa agregados por minuto.

O PCM bruto não é persistido. Cada janela de 100 ms gera métricas objetivas; durante a ingestão elas também são resumidas em um registro por minuto e por sessão. Assim, sete dias correspondem a no máximo 10.080 pontos por dispositivo no histórico, e não milhões de janelas brutas.

## Retenção

`ACES_ACOUSTIC_DATA_RETENTION` define a retenção das janelas, dos agregados e das sessões concluídas. O padrão é `PT168H` (sete dias). A limpeza ocorre diariamente às 03:15 pelo cron configurável em `ACES_ACOUSTIC_PURGE_CRON`.

## Componente tonal mais energético

Além da lista de tons persistentes, o dashboard mostra o componente com maior energia acumulada entre os grupos tonais persistentes. Um grupo exige ao menos três janelas consecutivas dentro da tolerância de frequência. Novas janelas guardam frequência e magnitude dos até cinco picos tonais; sessões anteriores a essa alteração continuam mostrando a lista, mas não são usadas para declarar energia tonal dominante.
