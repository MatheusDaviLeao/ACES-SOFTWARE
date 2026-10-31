# Fase 3 — catálogo técnico, histórico e operação de dispositivos

## Objetivo entregue

A Fase 3 transforma a sessão acústica isolada em um fluxo técnico navegável:

1. o administrador cadastra um local e vincula um ou mais dispositivos;
2. o dispositivo abre sessões e envia janelas PCM à API de ingestão;
3. o backend persiste métricas, bandas, qualidade e indicadores experimentais;
4. analistas e administradores consultam locais monitorados, dispositivos, histórico e o dashboard de cada sessão.

O painel pertence à **Camada 1 — caracterização objetiva**. Ele não usa estrelas, comentários ou respostas perceptivas para classificar o local.

## Papéis e acessos

| Ação | Analista | Moderador | Administrador |
| --- | --- | --- | --- |
| Consultar catálogo técnico, sessões e dashboards | Sim | Não | Sim |
| Criar/editar dispositivo e vínculo com local | Não | Não | Sim |
| Moderar comentários e avaliações | Não | Sim | Sim |

As rotas técnicas são protegidas por `ANALYST` ou `ADMIN`; as rotas de administração de dispositivos são exclusivas de `ADMIN`.

## Dispositivo e local

Cada dispositivo possui um único local associado (`devices.establishment_id`). Um local pode ter vários dispositivos.

O administrador informa nome de exibição, versão do hardware e estado (`ACTIVE`, `INACTIVE` ou `ERROR`). O nome deve ser único dentro do local. Um dispositivo sem sessões pode ser movido para outro local; após existir qualquer sessão, essa movimentação é recusada para preservar a procedência do histórico acústico. Nesse caso, deve-se cadastrar outro dispositivo no novo local.

`lastMeasurementAt` registra a maior data de abertura de sessão recebida para o dispositivo. É um sinal operacional de atividade, não uma confirmação de calibração ou de qualidade metrológica.

## Fluxo de consulta

- `/dashboard`: catálogo de locais que têm dispositivo vinculado.
- `/dashboard/locais/:id`: dispositivos e histórico, com filtros por dispositivo, estado e período.
- `/dashboard/sessoes/:id`: série RMS/pico, bandas da última janela, P90−P10, eventos abruptos, tonalidade persistente e atividade.
- Enquanto a API retornar a sessão como `ACTIVE`, o dashboard consulta os dados a cada 5 segundos, somente em primeiro plano. O operador também pode atualizar manualmente. O polling para quando o estado for `COMPLETED` ou `FAILED`.

O espectro apresentado é da última janela disponível; a série temporal representa todas as janelas persistidas na sessão. A ausência de janelas é mostrada explicitamente, sem inferir que o ambiente é silencioso.

## Indicadores e limites atuais

- Intensidade e pico são exibidos em dBFS, uma escala digital relativa.
- A variação de intensidade é `P90 − P10` do RMS em dBFS entre as janelas da sessão; requer ao menos duas janelas.
- Evento abrupto é a regra experimental `pico − RMS >= 8 dB` em uma janela.
- Componente tonal persistente exige pelo menos três janelas consecutivas com picos próximos (tolerância de 25 Hz).
- Períodos de atividade agrupam janelas por minuto e comparam o RMS médio.

Essas regras são instrumentais e experimentais. Não equivalem a dB SPL/dB(A), diagnóstico, conforto, acessibilidade ou certificação. Dados sem calibração continuam identificados como não calibrados.

## API administrativa de dispositivos

| Método | Rota | Finalidade |
| --- | --- | --- |
| `GET` | `/api/admin/devices?establishmentId={id}` | Lista dispositivos de um local para gestão. |
| `POST` | `/api/admin/devices` | Cria um dispositivo. |
| `PATCH` | `/api/admin/devices/{id}` | Atualiza configuração e, se ainda não houver sessões, local. |

Os índices Flyway `V8__add_dashboard_query_indexes.sql` aceleram a consulta por dispositivo/data das sessões e a ordenação temporal das janelas.

## Fora do escopo da Fase 3

- autenticação própria do hardware, checksum e recuperação de perda/duplicação de frames;
- validação física e calibração do microfone;
- streaming bidirecional ou WebSocket (o polling moderado atende sessões ativas nesta etapa);
- associação entre as métricas objetivas e avaliações perceptivas/estrelas;
- inferências de aprendizado de máquina sobre conforto ou sensibilidade auditiva.
