# SDO APH — projeto Android (versão 1.3.0)

Projeto Android que abre a ficha HTML em um WebView e acrescenta rastreamento nativo por serviço Android em primeiro plano.

## Alterações da versão 1.3.0
- Chave da IA embutida em `app/src/main/assets/chave.js`. **Qualquer pessoa com o APK ou este projeto consegue extraí-la:** não distribua.
- Correções: atendimento não é mais apagado se a gravação falhar; a IA tenta outro modelo em limite/instabilidade; a mesma foto pode ser lida de novo; botão Copiar da ficha.

## Alterações da versão 1.2.0
- Anexos podem ser baixados no app; seleção de várias fotos e de PDF.
- GPS: corrigida a contagem duplicada após recarregar, a detecção de paradas e a perda dos últimos pontos; trajetos cifrados e apagados ao encerrar.
- Chave da IA cifrada; aviso antes de enviar dados ao Google; modelos Gemini atualizados.
- Capturas de tela bloqueadas, navegação restrita, política de conteúdo (CSP), jsPDF incluído no app.

## Como abrir
1. Extraia a pasta `SDO-APH-Android`.
2. Abra a pasta no Android Studio.
3. Use Android Gradle Plugin 8.7.3, Gradle 8.9 e Android SDK 35.
4. Conecte um aparelho Android e execute pelo Android Studio.
5. Conceda localização precisa e notificações. Nas configurações do aparelho, permita uso de bateria irrestrito/atividade em segundo plano para o SDO APH, se disponível.

## Limitações e validação pendente
- Este pacote contém `gradle-wrapper.properties`, mas **não contém `gradlew`, `gradlew.bat` nem `gradle-wrapper.jar`**. Abra pelo Android Studio para sincronizar/compilar; o wrapper de linha de comando ainda precisa ser gerado pelo Android Studio ou por uma instalação local do Gradle.
- Não foi possível compilar nem testar em aparelho físico neste ambiente. O projeto precisa ser sincronizado e executado no Android Studio antes de uso.
- O rastreamento em segundo plano não é garantido: desligamento forçado, encerramento pelo sistema, falta de sinal, revogação de permissões, restrições do fabricante ou fim do período do wake lock podem interromper a coleta.
- O `PARTIAL_WAKE_LOCK` aumenta o consumo de bateria. Faça testes reais no modelo de aparelho utilizado na viatura.
- PDFs e anexos baixados ficam SEM criptografia na pasta Downloads.
- O app não tem senha própria nem apagamento automático de fichas antigas.
- O mapa de hospitais continua baseado em consulta ao OpenStreetMap/Overpass e links externos; não foi incorporado um mapa interativo offline.
- Fichas, anexos, trajetos e chave da IA são cifrados com o Android Keystore. A lista de PS favoritos não é cifrada.
- O uso de IA transmite imagens e/ou dados enviados pelo usuário ao serviço externo configurado. Não inserir dados reais de vítimas sem avaliação de privacidade, autorização institucional e adequação à LGPD.
- O aplicativo é apoio de registro e consulta; não substitui protocolos oficiais, regulação, Central de Operações nem decisões da equipe.

## Testes recomendados antes de qualquer uso operacional
1. Criar uma ocorrência de teste, iniciar GPS, registrar pontos e encerrar.
2. Criar outra ocorrência e confirmar que a distância e o histórico começam do zero.
3. Manter o serviço ativo com a tela apagada por período prolongado e conferir os pontos após reabrir o app.
4. Testar com economia de bateria ativada/desativada e em áreas com sinal fraco.
5. Gerar PDF conectado e sem internet; confirmar o local do arquivo.
6. Testar restauração/abertura de fichas salvas e anexos.
7. Revisar segurança, retenção e acesso aos dados com a instituição antes de qualquer piloto real.


## Atualização 1.4.0 (layout e ajustes solicitados)
- Interface escura com cartões, botões coral, cabeçalho e navegação inferior inspirados nas imagens de referência.
- Opção “Veículo se evadiu do local” no acidente de trânsito.
- Captura de foto pela câmera no seletor Android quando o campo solicita captura; a foto feita pela câmera é gravada em Pictures/SDO-APH (MediaStore). Fotos existentes podem ser escolhidas da galeria.
- Rastreio: paradas deixam de ser classificadas automaticamente como hospital. A parada deve ser confirmada pelo usuário; a sugestão de base exige retorno próximo ao ponto inicial e pelo menos 100 m percorridos.
- Ajustado o limiar mínimo de acumulação de pontos GPS para reduzir perda de pequenos segmentos. A distância GPS continua sendo estimativa e deve ser conferida no odômetro físico.
- Instrução da análise por IA reforçada para ler explicitamente lesões e mecanismo/evento, sem descartar lesões apenas por sinais vitais normais.

**Atenção:** este pacote contém o projeto-fonte Android. A compilação final e os testes em aparelho Android ainda precisam ser realizados no Android Studio, com permissões de câmera/localização e teste real de rota. A distância GPS não substitui o odômetro da viatura. A análise por IA é apoio e deve ser conferida pelo profissional e pelo protocolo institucional vigente.


### Versão 1.4.1
- Reordenados os campos de sinais vitais para FC, FR, PA e saturação, nessa ordem; horário da aferição aparece ao final.
