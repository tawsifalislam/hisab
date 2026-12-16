// send-feedback: saves Hisab মতামত and emails it via Brevo.
// Secrets: BREVO_API_KEY, FEEDBACK_FROM_EMAIL (verified Brevo sender),
// FEEDBACK_TO_EMAIL (comma separated, default owner emails).
// Deploy with Verify JWT ON (app sends user JWT; anon key fallback accepted
// only if function deployed with JWT off — row is still saved either way).
const SUPABASE_URL = Deno.env.get("SUPABASE_URL")!;
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
const ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
const BREVO_KEY = Deno.env.get("BREVO_API_KEY") ?? "";
const FROM = Deno.env.get("FEEDBACK_FROM_EMAIL") ?? "weblow.contact@gmail.com";
const TO = (Deno.env.get("FEEDBACK_TO_EMAIL") ??
  "tawsifalislam.if@gmail.com,weblow.contact@gmail.com")
  .split(",").map((s) => s.trim()).filter(Boolean);

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status, headers: { "Content-Type": "application/json" },
  });
}
const esc = (s: string) =>
  s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

Deno.serve(async (req) => {
  if (req.method !== "POST") return json({ error: "method" }, 405);
  let body: Record<string, unknown>;
  try { body = await req.json(); } catch { return json({ error: "bad json" }, 400); }
  const message = String(body.message ?? "").trim().slice(0, 4000);
  if (!message) return json({ error: "message required" }, 400);
  const ratingRaw = Number(body.rating ?? 0);
  const rating = ratingRaw >= 1 && ratingRaw <= 5 ? Math.round(ratingRaw) : null;
  const row = {
    user_id: typeof body.user_id === "string" && body.user_id ? body.user_id : null,
    name: String(body.name ?? "").slice(0, 200),
    shop_name: String(body.shop_name ?? "").slice(0, 200),
    phone: String(body.phone ?? "").slice(0, 50),
    rating, message,
    app_version: String(body.app_version ?? "").slice(0, 50),
  };
  // Rate limit: max 5 per user/phone per hour.
  if (row.user_id || row.phone) {
    const since = new Date(Date.now() - 3600_000).toISOString();
    const col = row.user_id ? `user_id=eq.${row.user_id}` : `phone=eq.${encodeURIComponent(row.phone)}`;
    const check = await fetch(
      `${SUPABASE_URL}/rest/v1/app_feedback?select=id&${col}&created_at=gte.${since}`,
      { headers: { apikey: SERVICE_KEY, Authorization: `Bearer ${SERVICE_KEY}` } },
    );
    if (check.ok && (await check.json()).length >= 5)
      return json({ error: "rate limited" }, 429);
  }
  const ins = await fetch(`${SUPABASE_URL}/rest/v1/app_feedback`, {
    method: "POST",
    headers: {
      apikey: SERVICE_KEY, Authorization: `Bearer ${SERVICE_KEY}`,
      "Content-Type": "application/json", Prefer: "return=representation",
    },
    body: JSON.stringify(row),
  });
  if (!ins.ok) return json({ error: "save failed" }, 500);
  const saved = (await ins.json())[0];

  let emailed = false;
  if (BREVO_KEY) {
    const stars = rating ? "★".repeat(rating) + "☆".repeat(5 - rating) : "-";
    const html = `<h2>হিসাব অ্যাপ — নতুন মতামত</h2>
      <p><b>নাম:</b> ${esc(row.name || "-")}<br>
      <b>দোকান:</b> ${esc(row.shop_name || "-")}<br>
      <b>মোবাইল:</b> ${esc(row.phone || "-")}<br>
      <b>রেটিং:</b> ${stars}<br>
      <b>সংস্করণ:</b> ${esc(row.app_version || "-")}</p>
      <p>${esc(message).replace(/\n/g, "<br>")}</p>`;
    const mail = await fetch("https://api.brevo.com/v3/smtp/email", {
      method: "POST",
      headers: { "api-key": BREVO_KEY, "Content-Type": "application/json" },
      body: JSON.stringify({
        sender: { name: "Hisab App", email: FROM },
        to: TO.map((email) => ({ email })),
        subject: `হিসাব মতামত${rating ? ` (${rating}★)` : ""} — ${row.shop_name || row.name || "ব্যবহারকারী"}`,
        htmlContent: html,
      }),
    });
    emailed = mail.ok;
    if (emailed && saved?.id) {
      await fetch(`${SUPABASE_URL}/rest/v1/app_feedback?id=eq.${saved.id}`, {
        method: "PATCH",
        headers: {
          apikey: SERVICE_KEY, Authorization: `Bearer ${SERVICE_KEY}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ emailed: true }),
      });
    }
  }
  return json({ ok: true, emailed, saved: true });
});
