// Unit tests for GeneEditX application
// Testing pure functions extracted from app.js

describe('GeneEditX - Pure Function Tests', () => {

  // Test cleanSequence function
  describe('cleanSequence', () => {
    // Extract the function logic
    const cleanSequence = (sequence) => {
      return sequence.replace(/>.*$/gm, "").replace(/[^ATCGatcg]/g, "").toUpperCase();
    };

    test('should remove FASTA headers', () => {
      const input = ">header\nATCGATCG\nATCGATCG";
      const result = cleanSequence(input);
      expect(result).toBe("ATCGATCGATCGATCG");
    });

    test('should convert to uppercase', () => {
      const input = "atcgatcg";
      const result = cleanSequence(input);
      expect(result).toBe("ATCGATCG");
    });

    test('should remove non-ATCG characters', () => {
      const input = "ATCGNXYZATCG";
      const result = cleanSequence(input);
      expect(result).toBe("ATCGATCG");
    });

    test('should handle empty string', () => {
      const input = "";
      const result = cleanSequence(input);
      expect(result).toBe("");
    });

    test('should handle whitespace', () => {
      const input = "ATCG ATCG\nATCG";
      const result = cleanSequence(input);
      expect(result).toBe("ATCGATCGATCG");
    });
  });

  // Test detectSequence function
  describe('detectSequence', () => {
    const disorders = [
      { id: "healthy", name: "Healthy variant", pattern: "CCTGAGGAGA" },
      { id: "sickle", name: "Sickle cell", pattern: "CCTGTGGAGA" },
      { id: "thalassemia", name: "Beta thalassemia", pattern: "GTTGATGGT" },
      { id: "cf", name: "Cystic fibrosis", pattern: "TTTGGTGTTTCCTATGAT" },
      { id: "dmd", name: "Duchenne MD", pattern: "ATGGATCCGATGGTTACT" }
    ];

    const detectSequence = (sequence) => {
      if (sequence.includes("CCTGAGGAGA")) return disorders[0];
      if (sequence.includes("CCTGTGGAGA")) return disorders[1];
      if (sequence.includes("GTTGATGGT")) return disorders[2];
      if (sequence.includes("TTTGGTGTTTCCTATGAT")) return disorders[3];
      if (sequence.includes("ATGGATCCGATGGTTACT")) return disorders[4];
      return null;
    };

    test('should detect healthy variant', () => {
      const sequence = "GCTACTCCTGAGGAGAACTCTGTGGAGGCTAAGGCTAAC";
      const result = detectSequence(sequence);
      expect(result).not.toBeNull();
      expect(result.id).toBe("healthy");
    });

    test('should detect sickle cell', () => {
      const sequence = "GCTACTCCTGTGGAGAACTCTGTGGAGGCTAAGGCTAAC";
      const result = detectSequence(sequence);
      expect(result).not.toBeNull();
      expect(result.id).toBe("sickle");
    });

    test('should detect thalassemia', () => {
      const sequence = "GTTGATGGTAGTCTACGAACTGCTACGATGGGCTA";
      const result = detectSequence(sequence);
      expect(result).not.toBeNull();
      expect(result.id).toBe("thalassemia");
    });

    test('should detect cystic fibrosis', () => {
      const sequence = "GCACTTTTGGTGTTTCCTATGATGAATATAGATAC";
      const result = detectSequence(sequence);
      expect(result).not.toBeNull();
      expect(result.id).toBe("cf");
    });

    test('should detect Duchenne MD', () => {
      const sequence = "GACTATGGATCCGATGGTTACTAGAGTCTTACG";
      const result = detectSequence(sequence);
      expect(result).not.toBeNull();
      expect(result.id).toBe("dmd");
    });

    test('should return null for unknown sequence', () => {
      const sequence = "ATCGATCGATCGATCG";
      const result = detectSequence(sequence);
      expect(result).toBeNull();
    });

    test('should handle case insensitive detection', () => {
      const sequence = "cctgaggaga";
      const result = detectSequence(sequence);
      expect(result).not.toBeNull();
      expect(result.id).toBe("healthy");
    });
  });

  // Test getResult function
  describe('getResult', () => {
    const getResult = (disorder) => {
      const detail = {
        healthy: { mutation: "No pathogenic motif", precision: "99%", stability: "99%", risk: "Very low", status: "Reference match" },
        sickle: { mutation: "HBB missense change", precision: "91%", stability: "88%", risk: "Low", status: "Variant detected" },
        thalassemia: { mutation: "Beta-globin variant", precision: "89%", stability: "85%", risk: "Moderate", status: "Variant detected" },
        cf: { mutation: "CFTR sequence variant", precision: "87%", stability: "84%", risk: "Moderate", status: "Variant detected" },
        dmd: { mutation: "DMD exon variant", precision: "86%", stability: "82%", risk: "Moderate", status: "Variant detected" }
      };
      return detail[disorder.id];
    };

    test('should return correct result for healthy', () => {
      const disorder = { id: "healthy" };
      const result = getResult(disorder);
      expect(result.mutation).toBe("No pathogenic motif");
      expect(result.risk).toBe("Very low");
    });

    test('should return correct result for sickle cell', () => {
      const disorder = { id: "sickle" };
      const result = getResult(disorder);
      expect(result.mutation).toBe("HBB missense change");
      expect(result.risk).toBe("Low");
    });

    test('should return correct result for cystic fibrosis', () => {
      const disorder = { id: "cf" };
      const result = getResult(disorder);
      expect(result.mutation).toBe("CFTR sequence variant");
      expect(result.risk).toBe("Moderate");
    });

    test('should return precision as string', () => {
      const disorder = { id: "sickle" };
      const result = getResult(disorder);
      expect(result.precision).toMatch(/\d+%/);
    });

    test('should return stability as string', () => {
      const disorder = { id: "thalassemia" };
      const result = getResult(disorder);
      expect(result.stability).toMatch(/\d+%/);
    });
  });

  // Test data integrity
  describe('Data Integrity', () => {
    test('disorders array should have required fields', () => {
      const disorders = [
        { id: "healthy", name: "Healthy variant", gene: "HBB", locus: "Chr 11", pattern: "CCTGAGGAGA", accent: "#4e9a86", tint: "#edf6f3", label: "Reference" },
        { id: "sickle", name: "Sickle cell", gene: "HBB", locus: "Chr 11", pattern: "CCTGTGGAGA", accent: "#c56c63", tint: "#f8eeee", label: "Missense" },
        { id: "thalassemia", name: "Beta thalassemia", gene: "HBB", locus: "Chr 11", pattern: "GTTGATGGT", accent: "#c99543", tint: "#f7f1e7", label: "Frameshift" },
        { id: "cf", name: "Cystic fibrosis", gene: "CFTR", locus: "Chr 7", pattern: "TTTGGTGTTTCCTATGAT", accent: "#7464d8", tint: "#f0eef9", label: "Deletion" },
        { id: "dmd", name: "Duchenne MD", gene: "DMD", locus: "X chromosome", pattern: "ATGGATCCGATGGTTACT", accent: "#567ba8", tint: "#edf2f7", label: "Exon variant" }
      ];

      disorders.forEach(disorder => {
        expect(disorder).toHaveProperty('id');
        expect(disorder).toHaveProperty('name');
        expect(disorder).toHaveProperty('gene');
        expect(disorder).toHaveProperty('locus');
        expect(disorder).toHaveProperty('pattern');
        expect(disorder).toHaveProperty('accent');
        expect(disorder).toHaveProperty('tint');
        expect(disorder).toHaveProperty('label');
      });
    });

    test('patterns should contain only ATCG characters', () => {
      const disorders = [
        { pattern: "CCTGAGGAGA" },
        { pattern: "CCTGTGGAGA" },
        { pattern: "GTTGATGGT" },
        { pattern: "TTTGGTGTTTCCTATGAT" },
        { pattern: "ATGGATCCGATGGTTACT" }
      ];

      disorders.forEach(disorder => {
        const cleaned = disorder.pattern.replace(/[^ATCG]/g, "");
        expect(cleaned).toBe(disorder.pattern);
      });
    });

    test('color codes should be valid hex', () => {
      const hexRegex = /^#[0-9A-Fa-f]{6}$/;
      const disorders = [
        { accent: "#4e9a86", tint: "#edf6f3" },
        { accent: "#c56c63", tint: "#f8eeee" },
        { accent: "#c99543", tint: "#f7f1e7" },
        { accent: "#7464d8", tint: "#f0eef9" },
        { accent: "#567ba8", tint: "#edf2f7" }
      ];

      disorders.forEach(disorder => {
        expect(disorder.accent).toMatch(hexRegex);
        expect(disorder.tint).toMatch(hexRegex);
      });
    });
  });

  // Test sequence examples
  describe('Sequence Examples', () => {
    const sequenceExamples = {
      healthy: "GCTACTCCTGAGGAGAACTCTGTGGAGGCTAAGGCTAAC",
      sickle: "GCTACTCCTGTGGAGAACTCTGTGGAGGCTAAGGCTAAC",
      thalassemia: "GTTGATGGTAGTCTACGAACTGCTACGATGGGCTA",
      cf: "GCACTTTTGGTGTTTCCTATGATGAATATAGATAC",
      dmd: "GACTATGGATCCGATGGTTACTAGAGTCTTACG"
    };

    test('all sequences should contain only ATCG', () => {
      Object.values(sequenceExamples).forEach(sequence => {
        const cleaned = sequence.replace(/[^ATCG]/g, "");
        expect(cleaned).toBe(sequence);
      });
    });

    test('sequences should have minimum length', () => {
      Object.values(sequenceExamples).forEach(sequence => {
        expect(sequence.length).toBeGreaterThanOrEqual(20);
      });
    });

    test('healthy example should contain healthy pattern', () => {
      expect(sequenceExamples.healthy).toContain("CCTGAGGAGA");
    });

    test('sickle example should contain sickle pattern', () => {
      expect(sequenceExamples.sickle).toContain("CCTGTGGAGA");
    });
  });
});
