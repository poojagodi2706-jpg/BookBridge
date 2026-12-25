# BookBridge — Desktop & Laptop Digital Public Library and Book Exchange

A complete, standalone **HTML5 + CSS3 + JavaScript** website built primarily for **PC and laptop browsers**.

- **Zero AI / Zero Gemini**: No Gemini API, no API keys, no chatbots, no paid APIs.
- **Login-First Protection**: Users must **Register** or **Sign In** before opening the Home Dashboard, Reading Library, Exchange Dashboard, Wishlist, Suggestions, Reading History, or About Us.
- **54 Real Books** across 10 genres with genuine `https://` reading links (Project Gutenberg, Open Library, MIT OpenCourseWare, Caltech, author open editions).
- **3 Display Modes**: Light Mode, Dark Mode, and Eye Protection Mode (warm sepia) saved in `localStorage`.
- **Book Exchange Only**: Peer-to-peer book swaps with live dashboard totals — **no donations**.
- **Secure Local Auth**: Salted **PBKDF2-SHA256** password hashing via Web Crypto API (never stores plain-text passwords).

## Step-by-Step: How to Run on Your PC / Laptop

1. Download or unzip `bookbridge-web.zip`.
2. Open a terminal inside the `bookbridge-web/` folder and run:
   ```bash
   python3 -m http.server 8080
   ```
3. Open your browser and visit `http://localhost:8080`.
4. Click **Create Account**, register with your name, email, and an 8+ character password (letters + numbers), and enter BookBridge.

*(Using `http://localhost:8080` guarantees browser Web Crypto password hashing works smoothly everywhere.)*

## Step-by-Step: Free Online Hosting & Free URL

### Option A — Netlify Drop (Fastest, no coding needed)
1. Visit [app.netlify.com/drop](https://app.netlify.com/drop) and sign in free.
2. Drag and drop the unzipped **`bookbridge-web`** folder onto the page.
3. Netlify instantly publishes your site over HTTPS with a free `https://<site-name>.netlify.app` URL (you can rename the subdomain in Site Settings).

### Option B — GitHub Pages (Permanent free URL)
1. Create a free repository on GitHub (e.g., `bookbridge`).
2. Upload everything **inside** `bookbridge-web/` (`index.html`, `style.css`, `script.js`, `books-data.js`, `assets/`, etc.) to the repository root.
3. Go to **Settings → Pages**, choose **Deploy from a branch → main → /(root)**, and click **Save**.
4. Your site goes live at `https://<your-username>.github.io/bookbridge/`.

### Option C — Cloudflare Pages
1. Sign in free at [dash.cloudflare.com](https://dash.cloudflare.com) → **Workers & Pages → Create → Pages → Direct Upload**.
2. Upload the `bookbridge-web/` folder to get a free `https://<project>.pages.dev` URL.

## Optional: Upgrade to Shared Cloud Data (Firebase Auth & Firestore)

By default, accounts, wishlists, reading history, and exchanges are saved locally inside each browser's `localStorage`.

To share exchange listings across different laptops/users online:
1. Create a free project at [console.firebase.google.com](https://console.firebase.google.com).
2. Enable **Authentication → Sign-in method → Email/Password**.
3. Create **Cloud Firestore** with strict rules so users only edit their own private records and listings:
   - `users/{uid}`: owner read/write only
   - `exchange_listings/{id}`: authenticated read; owner create/update/delete
   - `exchange_requests/{id}`: requester or owner read/update only
4. Copy `firebase-config.example.js` to `firebase-config.js` and fill in your Firebase Web App config (no admin secrets!).
