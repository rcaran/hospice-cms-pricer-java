# Regressão COBOL x API Java

Este diretório concentra a validação de paridade entre a API Java e a saída do pricer COBOL.

## Objetivo

O teste e2e principal desta pasta garante que a API `POST /api/v1/hospice/price` produza o mesmo resultado do arquivo `RATEFILE` gerado pelos programas COBOL a partir dos casos definidos em `GENDATA.cbl`.

O golden source da comparação é o par de arquivos abaixo:

- `../hospice-pricer-cobol/run/BILLFILE` — entrada COBOL com 45 cenários
- `../hospice-pricer-cobol/run/RATEFILE` — saída COBOL esperada para os mesmos 45 cenários

## Testes desta pasta

### `CobolRatefileRestAssuredParityTest`

Suíte e2e oficial de paridade.

- Usa `Rest Assured`
- Sobe a aplicação com `SpringBootTest(webEnvironment = RANDOM_PORT)`
- Executa `45` casos parametrizados
- Envia requisições reais para `POST /api/v1/hospice/price`
- Compara a resposta com o `RATEFILE`

Campos validados por caso:

- `returnCode`
- `payAmountTotal`
- `payAmt1`
- `payAmt2`
- `payAmt3`
- `payAmt4`
- `naAddOnPay1`
- `naAddOnPay2`
- `highRhcDays`
- `lowRhcDays`
- `eolAddOnDayPayments[0..6]`

Regras da comparação:

- tolerância monetária de `0.01`
- campos monetários omitidos no JSON são tratados como `0.00`
- pagamentos EOL ausentes no JSON também são tratados como zero

### `CobolParityRegressionTest`

Suíte unitária/regressiva de apoio.

- Chama diretamente as strategies Java
- Não faz chamada HTTP
- Serve para validar regras de cálculo específicas com menor custo de execução
- Mantém alinhamento com peculiaridades do golden COBOL, incluindo o caso `TC27B`

## Classes de suporte

### `support/BillfileScenarioLoader`

Lê o `BILLFILE` e converte cada registro em um `PricingRequest`.

Responsabilidades:

- extrair o `caseId` a partir dos bytes `308-315`
- montar os campos básicos da request (`providerNumber`, `npi`, datas, CBSA, QIP)
- converter as 4 faixas `BILL-GROUP1..4` em `lineItems`
- preservar o `slot` COBOL original em cada line item

O campo `slot` é importante porque o COBOL processa por posição de grupo, não apenas por revenue code. Sem isso, vários casos deixariam de bater com o `RATEFILE`.

### `support/RatefileExpectationParser`

Lê o `RATEFILE` e converte cada registro em um `RatefileExpectation`.

Responsabilidades:

- extrair `caseId`
- extrair pagamentos por slot (`payAmt1..4`)
- extrair pagamentos de add-on (`naAddOnPay1`, `naAddOnPay2`, `eolAddOnDayPayments`)
- extrair `payAmountTotal`
- extrair `returnCode`
- extrair `highRhcDays` e `lowRhcDays`

### `support/CobolRecordSupport`

Funções utilitárias para leitura posicional de registros COBOL:

- normalização para comprimento fixo
- slicing por offsets 1-based
- parsing de inteiros
- parsing de valores monetários `9(06)V99`

### `support/CobolFixturePaths`

Centraliza os caminhos dos arquivos COBOL usados pela suíte:

- `BILLFILE`
- `RATEFILE`

## Layout COBOL usado pelos parsers

Offsets relevantes do `RATEFILE`:

- `118-125` → `payAmt1`
- `150-157` → `payAmt2`
- `182-189` → `payAmt3`
- `214-221` → `payAmt4`
- `222-229` → `naAddOnPay1`
- `230-237` → `naAddOnPay2`
- `238-293` → `eolAddOnDayPayments`
- `294-301` → `payAmountTotal`
- `302-303` → `returnCode`
- `304-305` → `highRhcDays`
- `306-307` → `lowRhcDays`
- `308-315` → `caseId`

Offsets relevantes do `BILLFILE`:

- `1-10` → `npi`
- `11-16` → `providerNumber`
- `17-24` → `fromDate`
- `25-32` → `admissionDate`
- `43-47` → `providerCbsa`
- `48-52` → `beneficiaryCbsa`
- `65-66` → `priorBenefitDays`
- `67-68` → `priorBenefitDays2`
- `69-82` → unidades EOL/NA
- `93` → `qipIndicator`
- `94-221` → quatro grupos de line items
- `308-315` → `caseId`

## Casos cobertos

A suíte cobre os `45` registros reais produzidos pelo fluxo COBOL local:

- `TC01-TC41`
- variações adicionais como `TC08B`, `TC27A`, `TC27B`, `TC28A`, `TC28B`, `TC29A`, `TC29B`

## Comportamentos importantes de compatibilidade

### Preservação de slot COBOL

A API Java possui um campo opcional `slot` em `PricingRequest.LineItemRequest`.

Uso na suíte:

- quando a request nasce do `BILLFILE`, o slot original é preservado
- isso permite reproduzir casos em que `REV2`, `REV3` ou `REV4` estão preenchidos com grupos anteriores vazios

Sem esse campo, a API remapearia por revenue code e vários casos deixariam de refletir a saída original do COBOL.

### Peculiaridade de FY2016.1 (`TC27B`)

O COBOL grava `RTC=75` para `TC27B`, mas mantém `HIGH_DAYS=00` e `LOW_DAYS=00` no `RATEFILE`.

Essa peculiaridade está refletida tanto:

- na strategy Java
- quanto na suíte regressiva unitária

Isso evita falso positivo de divergência contra o golden file.

### Campos omitidos na resposta JSON

`PricingResponse` usa `JsonInclude.NON_NULL`.

Por isso, a suíte trata como zero:

- pagamentos nulos
- lista EOL ausente
- posições EOL ausentes

O objetivo é comparar o significado financeiro da resposta, não a materialização exata do JSON para campos zerados.

## Como executar

Executar apenas a suíte e2e de paridade:

```bash
mvn test -Dtest=CobolRatefileRestAssuredParityTest
```

Executar os parsers de fixtures:

```bash
mvn test -Dtest=BillfileScenarioLoaderTest,RatefileExpectationParserTest
```

Executar a regressão unitária desta pasta:

```bash
mvn test -Dtest=CobolParityRegressionTest
```

Executar a validação completa do módulo:

```bash
mvn verify
```

## Diagnóstico de falhas

Se um caso falhar na suíte e2e, o primeiro ponto de análise deve ser:

1. O `caseId` reportado no nome do teste
2. O registro correspondente no `BILLFILE`
3. O registro correspondente no `RATEFILE`
4. O campo divergente na mensagem de asserção

Checklist prático:

- falha em `RTC` ou `payAmountTotal`: provável desvio de regra de negócio
- falha em `payAmtN`: provável problema de slot, revenue code ou fórmula da strategy
- falha em `highRhcDays/lowRhcDays`: verificar regras FY2016.1+ e exceções de compatibilidade
- falha em EOL add-on: verificar normalização de campos nulos vs zero e cálculo SIA

## Evolução da suíte

Ao adicionar novos casos COBOL:

1. Regenerar `BILLFILE` e `RATEFILE`
2. Reexecutar os testes dos parsers
3. Reexecutar `CobolRatefileRestAssuredParityTest`

Não é necessário criar novos métodos de teste para cada caso, desde que o layout dos arquivos permaneça compatível.