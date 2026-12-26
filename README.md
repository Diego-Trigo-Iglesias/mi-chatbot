# Chatbot full stack

Chat web con frontend en Vue 3 + Vite y backend en Spring Boot 4 que consulta la API de OpenAI y guarda la conversación.

![Captura del chat](docs/chatbot.jpg)

| Carpeta | Contenido |
| --- | --- |
| `chatbot-frontend` | Interfaz (Vue 3, TypeScript, Vite) |
| `chatbot-backend/chatbot-backend` | API REST (Spring Boot, JPA, H2) |

## Cómo ejecutarlo

Requisitos: JDK 17 o superior, Node 24 y una clave de la API de OpenAI.

**Backend**, en <http://localhost:8080>:

```bash
cd chatbot-backend/chatbot-backend
export OPENAI_API_KEY=tu-clave      # PowerShell: $env:OPENAI_API_KEY = "tu-clave"
./mvnw spring-boot:run              # Windows: .\mvnw.cmd spring-boot:run
```

**Frontend**, en <http://localhost:5173>:

```bash
cd chatbot-frontend
npm install
npm run dev
```

## Configuración

| Variable | Por defecto | Para qué |
| --- | --- | --- |
| `OPENAI_API_KEY` | vacía | Clave de OpenAI. Sin ella, el chat responde con un error 502 |
| `OPENAI_MODEL` | `gpt-6-luna` | Modelo; debe admitir `reasoning_effort: none` |
| `CHAT_ALLOWED_ORIGINS` | `http://localhost:5173` | Orígenes permitidos por CORS, separados por comas |
| `CHAT_RATE_LIMIT_PER_MINUTE` | `10` | Mensajes por minuto y por IP |
| `CHAT_RATE_LIMIT_PER_DAY` | `300` | Mensajes al día entre todos los clientes |
| `VITE_API_URL` (frontend) | `http://localhost:8080/api/chat` | URL de la API; ver `chatbot-frontend/.env.example` |

## API

| Método | Ruta | Respuestas |
| --- | --- | --- |
| POST | `/api/chat/send` con `{"userId", "message"}` | `200` con la respuesta del bot, `400` si los datos no son válidos, `429` si se supera el límite, `502` si falla OpenAI |
| GET | `/api/chat/history/{userId}` | `200` con los mensajes en orden |

El mensaje admite hasta 2000 caracteres. `userId` es un identificador aleatorio que cada navegador genera y guarda en `localStorage`.

## Limitaciones

- **No hay cuentas de usuario.** Quien conozca un `userId` puede leer esa conversación. No lo uses para datos sensibles.
- **Los límites se cuentan en memoria** y por la IP que ve el servidor. Detrás de un proxy, todos los clientes compartirían IP salvo que configures las cabeceras reenviadas de Spring Boot. Pon además un límite de gasto en tu cuenta de OpenAI.
- **El bot no recuerda**: cada mensaje se envía a OpenAI sin los anteriores.
- **H2 está en memoria**: el historial se pierde al reiniciar el backend.

## Comprobaciones

```bash
./mvnw verify      # en chatbot-backend/chatbot-backend
npm run build      # en chatbot-frontend; incluye los tipos
```

GitHub Actions ejecuta ambas en cada push y cada pull request.
