import "dotenv/config";
import crypto from "node:crypto";
import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";

const app = express();
const port = Number(process.env.PORT || 3000);
const providerKey = process.env.NVIDIA_API_KEY;
const accessToken = process.env.GREED_ACCESS_TOKEN;
const baseUrl = (process.env.NVIDIA_BASE_URL || "https://integrate.api.nvidia.com/v1").replace(/\\/+$/, "");
const model = process.env.NVIDIA_MODEL || "meta/llama-3.3-70b-instruct";

if (!providerKey || !accessToken) {
  console.error("Set NVIDIA_API_KEY and GREED_ACCESS_TOKEN in the private server environment.");
  process.exit(1);
}

app.use(helmet());
app.use(express.json({ limit: "24kb" }));
app.use("/api/", rateLimit({ windowMs: 60_000, limit: 12, standardHeaders: "draft-7", legacyHeaders: false }));

function authorized(req) {
  const header = req.get("authorization") || "";
  const supplied = header.startsWith("Bearer ") ? header.slice(7) : "";
  const a = Buffer.from(supplied);
  const b = Buffer.from(accessToken);
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

app.get("/health", (_req, res) => res.json({ status: "ok", agent: "GREED", provider: "nvidia-nim" }));

app.post("/api/chat", async (req, res) => {
  if (!authorized(req)) return res.status(401).json({ error: "Unauthorized" });
  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  if (!message || message.length > 6000) {
    return res.status(400).json({ error: "Message must contain 1 to 6000 characters." });
  }

  try {
    const upstream = await fetch(baseUrl + "/chat/completions", {
      method: "POST",
      headers: {
        "Authorization": "Bearer " + providerKey,
        "Content-Type": "application/json",
        "Accept": "application/json"
      },
      body: JSON.stringify({
        model,
        messages: [
          {
            role: "system",
            content: "You are GREED, a helpful, honest, and safe AI assistant. Be clear, respectful, and age-appropriate. Do not claim to perform actions you have not performed."
          },
          { role: "user", content: message }
        ],
        max_tokens: 700,
        temperature: 0.7,
        stream: false
      }),
      signal: AbortSignal.timeout(45_000)
    });

    const data = await upstream.json();
    if (!upstream.ok) {
      console.error("NVIDIA NIM request failed:", upstream.status);
      return res.status(502).json({ error: "AI provider request failed. Check the NVIDIA model and server configuration." });
    }

    const reply = data.choices?.[0]?.message?.content;
    return res.json({ reply: typeof reply === "string" && reply.trim()
      ? reply.trim()
      : "I couldn’t create a response. Please try again." });
  } catch (error) {
    console.error("Chat request failed:", error?.name || "UnknownError");
    return res.status(502).json({ error: "The assistant service is temporarily unavailable." });
  }
});

app.listen(port, () => console.log("GREED server listening on port " + port));
