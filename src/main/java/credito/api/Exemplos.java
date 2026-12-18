package credito.api;

final class Exemplos {

    static final String APROVADO =
            """
            {
              "name": "Ana",
              "cpf": "00000000001",
              "creditScore": 800,
              "currentInvoiceAmount": 1200,
              "availableLimit": 900,
              "latePayments": 0,
              "spendingHistory": [
                800,
                900,
                1000
              ]
            }
            """;
    static final String REPROVADO =
            """
            {
              "name": "Bruno",
              "cpf": "00000000002",
              "creditScore": 599,
              "currentInvoiceAmount": 1200,
              "availableLimit": 900,
              "latePayments": 0,
              "spendingHistory": [
                800,
                900,
                1000
              ]
            }
            """;
    static final String INVALIDO =
            """
            {
              "name": "Ana",
              "cpf": "00000000001",
              "creditScore": 1001,
              "currentInvoiceAmount": 1200,
              "availableLimit": 900,
              "latePayments": 0,
              "spendingHistory": [
                800,
                900,
                1000
              ]
            }
            """;
    static final String COMPARAR =
            """
            {
              "name": "Ana",
              "cpf": "00000000001",
              "creditScore": 699,
              "currentInvoiceAmount": 1000,
              "availableLimit": 900,
              "latePayments": 1,
              "spendingHistory": [
                800,
                900,
                1000
              ]
            }
            """;
    static final String LOTE =
            """
            {
              "customers": [
                {
                  "customerId": "CLI-001",
                  "name": "Ana",
                  "cpf": "00000000001",
                  "creditScore": 800,
                  "currentInvoiceAmount": 1200,
                  "availableLimit": 900,
                  "latePayments": 0,
                  "spendingHistory": [
                    800,
                    900,
                    1000
                  ]
                },
                {
                  "customerId": "CLI-002",
                  "name": "Bruno",
                  "cpf": "00000000002",
                  "creditScore": 599,
                  "currentInvoiceAmount": 1200,
                  "availableLimit": 900,
                  "latePayments": 0,
                  "spendingHistory": [
                    800,
                    900,
                    1000
                  ]
                }
              ]
            }
            """;
    static final String LOTE_INVALIDO =
            """
            {
              "customers": [
                {
                  "customerId": "CLI-001",
                  "name": "Ana",
                  "cpf": "00000000001",
                  "creditScore": 800,
                  "currentInvoiceAmount": 1200,
                  "availableLimit": 900,
                  "latePayments": 0,
                  "spendingHistory": [
                    800,
                    900,
                    1000
                  ]
                },
                {
                  "customerId": "CLI-002",
                  "name": "Ana",
                  "cpf": "00000000001",
                  "creditScore": 1001,
                  "currentInvoiceAmount": 1200,
                  "availableLimit": 900,
                  "latePayments": 0,
                  "spendingHistory": [
                    800,
                    900,
                    1000
                  ]
                }
              ]
            }
            """;
    static final String ERRO =
            """
            {
              "type": "urn:rotativo:problema:invalid-fields",
              "title": "Dados inválidos",
              "status": 400,
              "detail": "Corrija os campos indicados e envie a solicitação novamente.",
              "instance": "/api/v1/credit-evaluations",
              "code": "INVALID_FIELDS",
              "fields": [
                "creditScore"
              ],
              "errors": [
                {
                  "field": "creditScore",
                  "message": "Informe um score entre 0 e 1000."
                }
              ],
              "errorId": "0e735ac1-70b4-4cca-89ff-c92eb4176f3c"
            }
            """;
}
