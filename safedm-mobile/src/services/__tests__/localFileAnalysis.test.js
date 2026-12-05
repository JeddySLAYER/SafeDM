/* eslint-env jest */
import { analyzeFileLocally } from "../localFileAnalysis";

describe("analyzeFileLocally", () => {
  test("flags disguised executables", () => {
    const result = analyzeFileLocally({ name: "facture.pdf.apk", size: 1200 });
    expect(result.status).toBe("DANGEROUS");
    expect(result.reasons.join(" ")).toMatch(/double extension/i);
  });

  test("reports APK inspection limits", () => {
    const result = analyzeFileLocally({ name: "application.apk" });
    expect(result.reasons.join(" ")).toMatch(/permissions et le certificat/i);
  });
});
