# LostSpam API SDK examples

This directory contains integrations for every language declared in `data/api-languages.json`:
PHP 7.4-8.6, browser JavaScript, Node.js 18+, Python, C#/.NET 6+, Java 17+ and Go 1.22+.
All clients use only their platform's standard/local libraries.

## Directory layout

- `{language}/simple` contains one public function. Put the LostSpam activation key and a stable installation ID in that function, then pass the form payload as an array/object/map. The function activates the installation, performs `/form/check` and returns the decoded response (Java returns JSON text).
- `{language}/sdk` contains one reusable API v2 client. Activation and refresh responses automatically update the client's in-memory JWE tokens.

Every `simple` and `sdk` directory also contains an executable usage example. Script languages use `example.php`, `example.js`, `example.py` or `example.html`; C# and Go use an `example` project; Java uses `Example.java`. Replace `YOUR_ACTIVATION_KEY`, `YOUR_STABLE_INSTALLATION_ID` and the sample domain before running an example.

The PHP source intentionally uses only syntax available in PHP 7.4. Its Composer constraint is `>=7.4 <8.7`, covering PHP 7.4 and every PHP 8.x release through PHP 8.6.

Run an example from its own `simple` or `sdk` directory:

| Language | Command |
|---|---|
| PHP | `php example.php` |
| JavaScript | Open `example.html` through an HTTP server |
| Node.js | `node example.js` |
| Python | `python example.py` |
| C# | `dotnet run --project example/Example.csproj` |
| Java | `javac -d build LostSpamSimple.java Example.java && java -cp build com.lostspam.simple.Example` for `simple`; use `LostSpamClient.java` and `com.lostspam.Example` for `sdk` |
| Go | `go run ./example` |

Do not place a real activation key in public browser JavaScript. For a public website, call the PHP, Node.js, Python, C#, Java or Go integration on your server.

## Full SDK method coverage

The language-specific naming follows the conventions of each language. Every client exposes equivalents of all operations currently declared in `api/openapi.json`:

| OpenAPI operation | HTTP route |
|---|---|
| `getHealth` | `GET /health` |
| `activateClient` | `POST /auth/activate` |
| `refreshToken` | `POST /auth/refresh` |
| `revokeCurrentClient` | `POST /auth/revoke` |
| `getLicenseStatus` | `GET /license/status` |
| `checkForm` | `POST /form/check` |
| `checkEmail` | `POST /email/check` |
| `checkAutoScope` | `POST /check` (deprecated compatibility route) |
| `getCacheStats` | `GET /cache/stats` |
| `getSocialSettings` | `GET /social/settings` |
| `updateSocialSettings` | `PUT /social/settings` |
| `listSocialRules` | `GET /rules` |
| `createSocialRule` | `POST /rules` |
| `deleteSocialRule` | `DELETE /rules?rule_id=...` |
| `createFeedback` | `POST /report` |
| `stripeWebhook` | `POST /billing/stripe-webhook` |
| `getBrowserSession` | `GET /auth/session` |
| `getAccount` | `GET /account` |
| `updateAccount` | `PUT /account` |
| `revokeAccountClient` | `POST /account/activations/revoke` |
| `listPlugins` | `GET /plugins` |
| `seedDemo` | `POST /demo/seed` (local/admin-IP only) |

Each SDK also exposes a low-level `request`/`Request` method for forward-compatible JSON routes.
Session-account methods require the `lostspam_session` cookie and `X-CSRF-Token`; browser JavaScript uses `credentials: include`. `stripeWebhook` accepts the already serialized raw event because the Stripe signature must be checked against those exact bytes.

## Form payload

A current `/form/check` request must include at least:

```json
{
  "request_id": "unique-request-id",
  "domain": "example.com",
  "form_id": "contact",
  "fields": {"email": "person@example.com", "message": "Hello"}
}
```
