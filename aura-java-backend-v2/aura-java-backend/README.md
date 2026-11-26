# Aura AI — Bezbedni Java Backend

Ovaj Java (Spring Boot) projekat prima zahteve sa tvog Netlify sajta (`POST /api/chat`), bezbedno cita `GEMINI_API_KEY` iz environment promenljive na serveru i vraca pravi odgovor AI modela u formatu `{ "reply": "..." }`.

## 1. Kako pokrenuti na serveru (Render / Railway / VPS)
1. Raspakuj folder `aura-java-backend` i otpremi ga na GitHub (ili direktno na Render / Railway kao Web Service / Docker).
2. U podesavanjima servera (Environment Variables) dodaj promenljivu:
   - `GEMINI_API_KEY` = tvoj novi Gemini API kljuc
3. Nakon pokretanja servera dobices javnu adresu, npr.:
   `https://aura-ai-backend.onrender.com`

## 2. Kako povezati sa tvojim `index.html` fajlom na Netlify-ju
1. Otvori svoj `index.html`.
2. Nadji liniju:
   `const DEFAULT_WEBHOOK_URL = "";`
3. Upisi svoju adresu sa `/api/chat` na kraju:
   `const DEFAULT_WEBHOOK_URL = "https://aura-ai-backend.onrender.com/api/chat";`
4. Sacuvaj `index.html` i ponovo ga otpremi na Netlify (`Publish`).
