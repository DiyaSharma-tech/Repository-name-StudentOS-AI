#!/usr/bin/env node
// Mock OpenAI-compatible chat-completions server for fully offline testing
// and demoing the AI Mentor provider chain (OpenAICompatibleAIProvider).
//   Run: node scripts/mock-ai-server.mjs [--port 8083]
// Point a provider at it with:
//   --studentos.ai.mentor.providers=groq
//   --studentos.ai.provider.groq.api-key=fake-key
//   --studentos.ai.provider.groq.base-url=http://localhost:8083/v1
//   --studentos.ai.provider.groq.model=test-model
// Returns a canned mentor reply (JSON answer/actions/category) so the whole
// chat pipeline can be exercised without any real AI account.
import { createRequire } from "node:module";
const require = createRequire("C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json");
const express = require("express");

const port = Number(process.argv[process.argv.indexOf("--port") + 1] || process.env.PORT || 8083);

const app = express();
app.use(express.json({ limit: "2mb" }));

app.get("/health", (_req, res) => res.json({ ok: true }));

app.post("/v1/chat/completions", (req, res) => {
  const messages = (req.body && req.body.messages) || [];
  const userText = messages.filter((m) => m.role === "user").map((m) => m.content || "").join(" ") || "";
  const systemText = messages.filter((m) => m.role === "system").map((m) => m.content || "").join(" ") || "";
  const model = (req.body && req.body.model) || "test-model";
  const mentionsCoding = /coding|problem|sql|dsa/i.test(userText);

  // Mock interview question generation (Part 9)
  if (systemText.includes("MOCK-INTERVIEW-GENERATOR")) {
    const count = Math.max(1, Number((userText.match(/Generate (\d+) questions/) || [])[1] || 5));
    const questions = Array.from({ length: count }, (_, i) => ({
      question: `Mock question ${i + 1}: explain one concept from the requested role and how you would apply it.`,
      type: i % 2 === 0 ? "TECHNICAL" : "BEHAVIORAL",
      difficulty: i < count / 2 ? "BEGINNER" : "INTERMEDIATE",
      topic: `topic-${i + 1}`,
      expectedConcepts: ["concept a", "concept b"],
    }));
    return res.json({ choices: [{ message: { role: "assistant", content: JSON.stringify({ questions }) } }] });
  }

  // Mock interview answer evaluation (Part 9)
  if (systemText.includes("MOCK-INTERVIEW-EVALUATOR")) {
    const content = JSON.stringify({
      technicalScore: 80, communicationScore: 75, relevanceScore: 82,
      clarityScore: 78, confidenceScore: 70, structureScore: 76,
      overallScore: 79, strengths: ["Clear structure", "Used a concrete example"],
      weaknesses: ["Could mention trade-offs"],
      improvementSuggestions: ["Add one more example", "Summarize at the end"],
      feedback: "Mock evaluation: solid answer with clear structure and a concrete example.",
    });
    return res.json({ choices: [{ message: { role: "assistant", content } }] });
  }

  const content = JSON.stringify({
    answer: "**Mock mentor reply (provider " + model + ").**\n\n- Point one about your question: \"" + userText.slice(0, 60) + "\"\n- Point two",
    actions: mentionsCoding
      ? [{ type: "OPEN_CODING", label: "Practice Coding" }]
      : [{ type: "OPEN_ROADMAP", label: "Open Roadmap" }],
    category: mentionsCoding ? "CODING" : "GENERAL",
  });
  res.json({
    choices: [{ message: { role: "assistant", content } }],
    usage: { prompt_tokens: 100, completion_tokens: 50, total_tokens: 150 },
  });
});

app.post("/v1/fail", (_req, res) => {
  res.status(500).json({ error: { message: "mock forced failure" } });
});

const server = app.listen(port, () => {
  console.log(`mock-ai-server listening on http://localhost:${port}/v1/chat/completions`);
  console.log("returns canned mentor replies; POST /v1/fail simulates an outage");
});

for (const signal of ["SIGINT", "SIGTERM"]) {
  process.on(signal, () => server.close(() => process.exit(0)));
}