// A stand-in for the provider, for end-to-end runs only. It records the last request it received so a test can check
// exactly what left the application, and answers like the Anthropic Messages API.
//   node e2e/support/assistant-stub.mjs            (port 4010, or STUB_PORT)
import { createServer } from "node:http";

let last = null;
const port = Number(process.env.STUB_PORT ?? 4010);

createServer((req, res) => {
  const chunks = [];
  req.on("data", (c) => chunks.push(c));
  req.on("end", () => {
    if (req.method === "GET" && req.url === "/__last") {
      res.writeHead(200, { "content-type": "application/json" });
      res.end(JSON.stringify(last));
      return;
    }
    if (req.method === "POST" && req.url === "/v1/messages") {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      last = { headers: req.headers, body };
      const material = body.messages?.[0]?.content ?? "";
      if (material.includes("FAIL-PLEASE")) {
        res.writeHead(500, { "content-type": "application/json" });
        res.end(JSON.stringify({ error: "stub failure for: " + material }));
        return;
      }
      res.writeHead(200, { "content-type": "application/json" });
      res.end(JSON.stringify({ content: [{ type: "text", text: "1. Start with the strongest image.\n2. Cut the first sentence.\n3. <b>Read it aloud.</b>" }] }));
      return;
    }
    res.writeHead(404);
    res.end();
  });
}).listen(port, () => console.log(`assistant stub on ${port}`));
