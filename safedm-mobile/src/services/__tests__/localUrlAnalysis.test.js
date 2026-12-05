/* eslint-env jest */
import { analyzeUrlLocally } from "../localUrlAnalysis";

describe("analyzeUrlLocally", () => {
  test("works offline for a normal HTTPS URL", () => {
    const result = analyzeUrlLocally("https://example.com/account");
    expect(result.status).toBe("SAFE");
    expect(result.domain).toBe("example.com");
  });

  test("flags a brand lookalike", () => {
    const result = analyzeUrlLocally("https://0range-bonus.xyz/login");
    expect(result.status).toBe("SUSPICIOUS");
    expect(result.reasons.join(" ")).toMatch(/Orange|domaine réel/i);
  });

  test("flags shortened links without resolving them", () => {
    const result = analyzeUrlLocally("https://bit.ly/abc");
    expect(result.status).toBe("SUSPICIOUS");
    expect(result.reasons.join(" ")).toMatch(/raccourci/i);
  });
});
