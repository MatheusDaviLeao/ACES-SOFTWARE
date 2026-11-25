# Documentação do ACES

Este diretório reúne contratos de API, planejamento e decisões de produto do ACES.

- [Modelo de indicadores](./modelo-de-indicadores.md): objetivo da plataforma, separação entre caracterização objetiva e avaliações perceptivas voluntárias.
- [Contrato inicial de áudio e métricas](./initial-api-contract.md): formato PCM, métricas digitais e rotas da Sprint 1.
- [Ingestão PCM e indicadores](./pcm-ingestion-and-dashboard-analysis.md): protocolo HTTP inicial, regras experimentais e atualização em tempo real.
- [Ingestão Wi-Fi do ACES2](./aces2-udp-ingestion.md): adaptador UDP que recebe o fluxo validado do ESP32.
- [Monitoramento ao vivo e histórico](./monitoramento-ao-vivo-e-historico.md): separação de consulta, agregados por minuto e retenção acústica.
- [Dashboards e YAMNet](./dashboards-e-yamnet.md): gráficos, métricas e eventos classificados.
- [Sprint 1](./sprint-1.md): arquitetura e execução da demonstração atual.
- [Status e planejamento](./status-e-planejamento.md): entregas, riscos e próximos passos.

> A FFT no backend deve ser validada com a disciplina: a especificação anterior previa processamento central na FPGA.
