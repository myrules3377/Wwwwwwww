import express from "express";
import cors from "cors";
import dotenv from "dotenv";

dotenv.config();
const app = express();
app.use(cors({ origin: process.env.ALLOWED_ORIGIN || "*" }));
app.use(express.json({ limit: "7mb" }));

const PORT = Number(process.env.PORT || 3000);
const BASE_URL = (process.env.AI_BASE_URL || "").trim();
const MODEL = (process.env.AI_MODEL || "").trim();
const API_KEY = (process.env.AI_API_KEY || "").trim();

const agentPrompts = {
  general: "Help with the request clearly. Ask for missing details when essential.",
  research: "Act as NOVA Research Agent. Separate verified facts from uncertainty. Never invent sources, citations, or live browsing.",
  notes: "Act as NOVA Notes Agent. Create clear structured notes, summaries, and checklists while preserving key details.",
  coding: "Act as NOVA Coding Agent. Provide maintainable code, comments, and error handling. Never claim code was run unless it was.",
  website: "Act as NOVA Website Agent. Design responsive accessible sites. Never claim a site is deployed unless it is.",
  planning: "Act as NOVA Planning Agent. Break goals into practical steps, dependencies, checkpoints, and risks.",
  android: "Act as NOVA Android Agent. Focus on Kotlin, Android architecture, lifecycle, permissions, and privacy.",
  screen: "Act as NOVA Screen Assistant. Only describe supplied visible content. Do not infer hidden information or claim actions.",
  security: "Act as NOVA Security Agent. Prioritize privacy, least privilege, secure secret handling, explicit consent, and confirmation.",
  automation: "Act as NOVA Automation Planner. Design workflows with approval checkpoints. Do not claim to execute external actions without connected tools."
};

function chooseAgent(message, requested) {
  if (typeof requested === "string" && requested !== "auto" && agentPrompts[requested]) return requested;
  const value = String(message || "").toLowerCase();
  if (/screen|screenshot|what is on my screen|this page|this app/.test(value)) return "screen";
  if (/android|apk|kotlin|manifest|permission/.test(value)) return "android";
  if (/code|bug|error|typescript|javascript|python|program|debug/.test(value)) return "coding";
  if (/website|web app|landing page|frontend|backend|deploy/.test(value)) return "website";
  if (/research|source|find information|compare facts|investigate/.test(value)) return "research";
  if (/note|summari[sz]e|minutes|document|outline/.test(value)) return "notes";
  if (/plan|roadmap|schedule|steps|organize/.test(value)) return "planning";
  if (/security|privacy|permission|password|secret|safe/.test(value)) return "security";
  if (/automate|workflow|repeat|routine/.test(value)) return "automation";
  return "general";
}

app.get("/health", (_req, res) => res.json({
  status: "ok",
  service: "NOVA Personal AI backend",
  providerConfigured: Boolean(BASE_URL && MODEL),
  providerMode: BASE_URL ? "OpenAI-compatible endpoint" : "not configured",
  model: BASE_URL && MODEL ? MODEL : null,
  usageCredits: false
}));

app.post("/api/chat", async (req, res) => {
  const rawMessages = Array.isArray(req.body?.messages) ? req.body.messages : [];
  const history = rawMessages
    .filter(item => item && typeof item === "object"
      && ["user", "assistant"].includes(item.role)
      && typeof item.content === "string")
    .slice(-20)
    .map(item => ({ role: item.role, content: item.content.slice(0, 20000) }));

  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  const conversation = history.length ? history : (message ? [{ role: "user", content: message }] : []);
  const lastUserMessage = [...conversation].reverse().find(item => item.role === "user")?.content || message;
  if (!lastUserMessage) return res.status(400).json({ error: "A message is required." });
  if (lastUserMessage.length > 20000) return res.status(413).json({ error: "Message is too long (maximum 20,000 characters)." });
  if (!BASE_URL || !MODEL) {
    return res.status(503).json({
      setupRequired: true,
      error: "Local AI is not configured. Set AI_BASE_URL and AI_MODEL in the backend .env file.",
      setup: "Example: AI_BASE_URL=http://127.0.0.1:11434/v1 and AI_MODEL=llama3.2:3b"
    });
  }

  let endpoint;
  try {
    const normalizedBase = new URL(BASE_URL);
    if (!["http:", "https:"].includes(normalizedBase.protocol)) throw new Error("Unsupported protocol");
    endpoint = new URL(`${BASE_URL.replace(/\/+$/, "")}/chat/completions`);
  } catch {
    return res.status(500).json({ error: "AI_BASE_URL must be a valid http:// or https:// URL." });
  }

  const agent = chooseAgent(lastUserMessage, req.body?.agent);
  const systemPrompt = [
    "You are NOVA, a personal AI assistant. Be helpful, clear, and honest about your capabilities.",
    "Do not claim to browse the internet, access files, control a phone, or execute external actions unless a connected tool actually did so.",
    "Never ask for passwords, API keys, or private authentication codes in chat.",
    "Require explicit user approval for sensitive actions such as sending, deleting, publishing, payments, or account/security changes.",
    "This app has no coin, credit, or token purchase system. Do not invent one.",
    agentPrompts[agent]
  ].join("\n\n");

  const headers = { "Content-Type": "application/json" };
  if (API_KEY) headers.Authorization = `Bearer ${API_KEY}`;
  try {
    const upstream = await fetch(endpoint, {
      method: "POST",
      headers,
      signal: AbortSignal.timeout(110000),
      body: JSON.stringify({
        model: MODEL,
        messages: [{ role: "system", content: systemPrompt }, ...conversation],
        temperature: 0.7,
        stream: false
      })
    });
    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      const detail = typeof data?.error?.message === "string"
        ? data.error.message : `Model server returned HTTP ${upstream.status}.`;
      return res.status(502).json({ error: detail });
    }
    const reply = data?.choices?.[0]?.message?.content;
    if (typeof reply !== "string" || !reply.trim()) {
      return res.status(502).json({ error: "The model server returned no text. Check that the model supports chat completions." });
    }
    return res.json({ reply: reply.trim(), agent, model: MODEL });
  } catch (error) {
    const timedOut = error instanceof Error && error.name === "TimeoutError";
    return res.status(502).json({
      error: timedOut
        ? "The model took too long to respond. Try a smaller local model or increase server resources."
        : "Could not connect to the configured model server. Check its URL and that it is running."
    });
  }
});

app.use((err, _req, res, _next) => {
  console.error(err);
  res.status(500).json({ error: "Unexpected server error." });
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`NOVA Personal AI backend listening on port ${PORT}`);
});
