# yanki-service

Monedero móvil **Yanki** (Parte III) con **Spring WebFlux + RxJava 3 + MongoDB** (`yanki_db`) y **Kafka**.
No llama por REST a ningún otro microservicio: todo es asíncrono por eventos.

## Reglas de negocio
| Regla | Dónde |
|---|---|
| Cualquier persona puede abrir un monedero: documento (DNI/CEX/Pasaporte), celular, IMEI y correo | `WalletServiceImpl.create` |
| Un celular = un monedero | índice único + validación |
| Pagos solo con números de celular | `YankiPaymentServiceImpl.pay` |
| Sin tarjeta: se usa el saldo propio del monedero | `chargeSender` / `creditReceiver` |
| Con tarjeta de débito vinculada: se carga/abona en su **cuenta principal** | evento a `account-service` |

## Saga de pago
```
POST /payments ─► ¿emisor vinculado?
   no ─► descuenta saldo local
   sí ─► DEBIT  (pagoId:DEBIT)  ─► account-service ─► APPROVED / REJECTED
                       │
             ¿receptor vinculado?
   no ─► abona saldo local ─► COMPLETED
   sí ─► CREDIT (pagoId:CREDIT) ─► APPROVED ─► COMPLETED
                                 └► REJECTED ─► compensación (devuelve al emisor) ─► REJECTED
```
El paso de la saga viaja en el `requestId` del evento, así el consumidor sabe qué hacer.

## Vinculación con tarjeta
`POST /wallets/{phone}/debit-card` → `linkStatus = PENDING` → evento a `debit-card-service` →
respuesta `LINKED` (guarda la cuenta principal) o `REJECTED` (vuelve a `NONE`).

## Endpoints (vía gateway `:8080`)
| Método | Ruta |
|---|---|
| GET/POST | `/api/v1/yanki/wallets` |
| GET/PUT/DELETE | `/api/v1/yanki/wallets/{phone}` |
| POST | `/api/v1/yanki/wallets/{phone}/debit-card` |
| GET | `/api/v1/yanki/wallets/{phone}/payments` |
| POST | `/api/v1/yanki/payments` |
| GET | `/api/v1/yanki/payments/{id}` |

Contrato: `src/main/resources/openapi/yanki-api.yaml`

## Ejecutar
```bash
mvn spring-boot:run      # puerto 8086
mvn clean verify
```
