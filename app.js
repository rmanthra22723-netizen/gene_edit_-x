const disorders = [
  { id: "healthy", name: "Healthy variant", gene: "HBB", locus: "Chr 11", pattern: "CCTGAGGAGA", accent: "#4e9a86", tint: "#edf6f3", label: "Reference" },
  { id: "sickle", name: "Sickle cell", gene: "HBB", locus: "Chr 11", pattern: "CCTGTGGAGA", accent: "#c56c63", tint: "#f8eeee", label: "Missense" },
  { id: "thalassemia", name: "Beta thalassemia", gene: "HBB", locus: "Chr 11", pattern: "GTTGATGGT", accent: "#c99543", tint: "#f7f1e7", label: "Frameshift" },
  { id: "cf", name: "Cystic fibrosis", gene: "CFTR", locus: "Chr 7", pattern: "TTTGGTGTTTCCTATGAT", accent: "#7464d8", tint: "#f0eef9", label: "Deletion" },
  { id: "dmd", name: "Duchenne MD", gene: "DMD", locus: "X chromosome", pattern: "ATGGATCCGATGGTTACT", accent: "#567ba8", tint: "#edf2f7", label: "Exon variant" }
];

const sequenceExamples = {
  healthy: "GCTACTCCTGAGGAGAACTCTGTGGAGGCTAAGGCTAAC",
  sickle: "GCTACTCCTGTGGAGAACTCTGTGGAGGCTAAGGCTAAC",
  thalassemia: "GTTGATGGTAGTCTACGAACTGCTACGATGGGCTA",
  cf: "GCACTTTTGGTGTTTCCTATGATGAATATAGATAC",
  dmd: "GACTATGGATCCGATGGTTACTAGAGTCTTACG"
};

let analysisHistory = [];

function cleanSequence(sequence) {
  return sequence.replace(/>.*$/gm, "").replace(/[^ATCGatcg]/g, "").toUpperCase();
}

function detectSequence(sequence) {
  if (sequence.includes("CCTGAGGAGA")) return disorders[0];
  if (sequence.includes("CCTGTGGAGA")) return disorders[1];
  if (sequence.includes("GTTGATGGT")) return disorders[2];
  if (sequence.includes("TTTGGTGTTTCCTATGAT")) return disorders[3];
  if (sequence.includes("ATGGATCCGATGGTTACT")) return disorders[4];
  return null;
}

function getResult(disorder) {
  const detail = {
    healthy: { mutation: "No pathogenic motif", precision: "99%", stability: "99%", risk: "Very low", status: "Reference match" },
    sickle: { mutation: "HBB missense change", precision: "91%", stability: "88%", risk: "Low", status: "Variant detected" },
    thalassemia: { mutation: "Beta-globin variant", precision: "89%", stability: "85%", risk: "Moderate", status: "Variant detected" },
    cf: { mutation: "CFTR sequence variant", precision: "87%", stability: "84%", risk: "Moderate", status: "Variant detected" },
    dmd: { mutation: "DMD exon variant", precision: "86%", stability: "82%", risk: "Moderate", status: "Variant detected" }
  };
  return detail[disorder.id];
}

function renderDiseaseGrid() {
  const grid = document.getElementById("diseaseGrid");
  grid.innerHTML = disorders.map((item, index) => `
    <article class="disease-card" data-disorder="${item.id}" style="--card-accent:${item.accent};--card-tint:${item.tint}">
      <div class="disease-icon">${["H","S","β","C","D"][index]}</div>
      <h3>${item.name}</h3>
      <p>${item.gene} · ${item.locus}<br>${item.label}</p>
      <span class="gene-tag">${item.gene}</span>
    </article>
  `).join("");

  grid.querySelectorAll(".disease-card").forEach(card => {
    card.addEventListener("click", () => {
      const disorder = disorders.find(item => item.id === card.dataset.disorder);
      document.getElementById("diseaseSelect").value = disorder.id === "healthy" ? "healthy" : disorder.id;
      document.getElementById("sequenceInput").value = sequenceExamples[disorder.id];
      updateCharacterCount();
      switchView("analysis");
    });
  });
}

function renderVariantTable(filter = "") {
  const table = document.getElementById("variantTable");
  const filtered = disorders.filter(item =>
    `${item.name} ${item.gene} ${item.locus}`.toLowerCase().includes(filter.toLowerCase())
  );
  table.innerHTML = `
    <div class="library-row header">
      <span></span><span>Condition</span><span>Gene</span><span>Locus</span><span>Variant class</span><span>Action</span>
    </div>
    ${filtered.map(item => `
      <div class="library-row" style="--row-accent:${item.accent};--row-tint:${item.tint}">
        <div class="table-icon">${item.name.charAt(0)}</div>
        <div><strong>${item.name}</strong><br><small>${item.pattern.slice(0, 12)}${item.pattern.length > 12 ? "…" : ""}</small></div>
        <span>${item.gene}</span>
        <span>${item.locus}</span>
        <span>${item.label}</span>
        <button class="table-action" type="button" data-table-disorder="${item.id}" aria-label="Analyze ${item.name}">→</button>
      </div>
    `).join("")}
  `;

  table.querySelectorAll("[data-table-disorder]").forEach(button => {
    button.addEventListener("click", () => {
      const disorder = disorders.find(item => item.id === button.dataset.tableDisorder);
      document.getElementById("diseaseSelect").value = disorder.id === "healthy" ? "healthy" : disorder.id;
      document.getElementById("sequenceInput").value = sequenceExamples[disorder.id];
      updateCharacterCount();
      switchView("analysis");
    });
  });
}

function switchView(viewName) {
  document.querySelectorAll(".view").forEach(view => view.classList.remove("active"));
  document.querySelectorAll(".nav-item").forEach(button => button.classList.remove("active"));

  const view = document.getElementById(`${viewName}View`);
  if (view) view.classList.add("active");
  const nav = document.querySelector(`.nav-item[data-view="${viewName}"]`);
  if (nav) nav.classList.add("active");

  const titles = {
    overview: ["GENOMIC WORKSPACE", "Overview"],
    analysis: ["SEQUENCE LAB", "Sequence analysis"],
    variants: ["REFERENCE DATABASE", "Variant library"],
    research: ["KNOWLEDGE CENTER", "Research"]
  };
  document.getElementById("pageEyebrow").textContent = titles[viewName][0];
  document.getElementById("pageTitle").textContent = titles[viewName][1];
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function highlightSequence(sequence, disorder) {
  if (!disorder) return [...sequence.slice(0, 250)].map(base => `<span class="base-normal">${base}</span>`).join("");
  const pattern = disorder.pattern;
  const visible = sequence.slice(0, 250);
  const index = visible.indexOf(pattern);
  if (index === -1) return [...visible].map(base => `<span class="base-normal">${base}</span>`).join("");

  const before = [...visible.slice(0, index)].map(base => `<span class="base-normal">${base}</span>`).join("");
  const after = [...visible.slice(index + pattern.length)].map(base => `<span class="base-normal">${base}</span>`).join("");
  const className = disorder.id === "healthy" ? "base-healthy" : "base-mutated";
  const marked = [...pattern].map(base => `<span class="${className}">${base}</span>`).join("");
  return before + marked + after;
}

function analyzeSequence() {
  const input = document.getElementById("sequenceInput");
  const sequence = cleanSequence(input.value);
  if (sequence.length < 20) {
    input.focus();
    input.style.borderColor = "#c56c63";
    setTimeout(() => { input.style.borderColor = ""; }, 1200);
    return;
  }

  const button = document.getElementById("analyzeButton");
  button.classList.add("loading");
  button.querySelector("span:nth-child(2)").textContent = "Analyzing sequence...";
  const reportCard = document.getElementById("reportCard");
  const existingLoading = reportCard.querySelector(".analysis-loading");
  if (existingLoading) existingLoading.remove();
  reportCard.insertAdjacentHTML("beforeend", `
    <div class="analysis-loading" aria-live="polite">
      <div class="loading-orbit">
        <div class="loading-strands"><i></i><i></i></div>
      </div>
      <h3>Scanning genomic pattern</h3>
      <p>Matching sequence against variant reference data</p>
      <div class="loading-track"><span></span></div>
    </div>
  `);

  setTimeout(() => {
    reportCard.querySelector(".analysis-loading")?.remove();
    const detected = detectSequence(sequence);
    const disorder = detected || {
      id: "unknown", name: "No reference match", gene: "Unknown", locus: "Unknown",
      pattern: "", accent: "#728095", tint: "#edf1f3", label: "Unknown"
    };
    const detail = detected ? getResult(disorder) : {
      mutation: "No pathogenic pattern identified",
      precision: "—", stability: "—", risk: "Unknown", status: "No match"
    };
    const selected = document.getElementById("diseaseSelect").value;

    document.querySelector(".empty-report")?.remove();
    document.getElementById("analysisOutput").innerHTML = `
      <div class="result-reveal">
      <div class="result-header">
        <div><p class="card-kicker">ANALYSIS RESULT</p><h2>${disorder.name}</h2></div>
        <span class="result-status ${detected && detected.id !== "healthy" ? "variant" : ""}">${detail.status}</span>
      </div>
      <div class="genomic-facts">
        <div class="fact"><small>Gene locus</small><strong>${disorder.gene} · ${disorder.locus}</strong></div>
        <div class="fact"><small>Mutation</small><strong>${detail.mutation}</strong></div>
        <div class="fact"><small>Off-target risk</small><strong>${detail.risk}</strong></div>
      </div>
      <div class="sequence-map">
        <div class="sequence-map-title"><strong>Sequence map</strong><span>${sequence.length} bases</span></div>
        <div class="base-row">${highlightSequence(sequence, detected)}</div>
      </div>
      <div class="genomic-facts">
        <div class="fact"><small>Reference precision</small><strong>${detail.precision}</strong></div>
        <div class="fact"><small>Stability estimate</small><strong>${detail.stability}</strong></div>
        <div class="fact"><small>Target</small><strong>${selected === "auto" ? "Auto detected" : "Selected condition"}</strong></div>
      </div>
      <div class="result-actions">
        <button type="button" id="saveResultButton">Save analysis</button>
        <button type="button" id="downloadResultButton">Export report</button>
      </div>
      </div>
    `;

    if (detected) {
      analysisHistory.unshift({ disorder, detail, sequence, time: new Date() });
      updateOverview();
      renderRecent();
    }

    document.getElementById("saveResultButton").addEventListener("click", () => {
      localStorage.setItem("helix_last_result", JSON.stringify({ disorder, detail, sequence }));
      document.getElementById("saveResultButton").textContent = "Saved";
    });

    document.getElementById("downloadResultButton").addEventListener("click", () => {
      const report = `HELIX GENOMIC ANALYSIS\n\nCondition: ${disorder.name}\nGene: ${disorder.gene}\nLocus: ${disorder.locus}\nMutation: ${detail.mutation}\nPrecision: ${detail.precision}\nStability: ${detail.stability}\nOff-target risk: ${detail.risk}\n\nSequence:\n${sequence}\n\nEducational research interface. Confirm findings with qualified genomic professionals.`;
      const blob = new Blob([report], { type: "text/plain" });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = "helix-genomic-report.txt";
      link.click();
      URL.revokeObjectURL(url);
    });

    button.classList.remove("loading");
    button.querySelector("span:nth-child(2)").textContent = "Analyze sequence";
  }, 1600);
}

function updateOverview() {
  document.getElementById("overviewCount").textContent = analysisHistory.length;
  document.getElementById("pathogenicCount").textContent = analysisHistory.filter(item => item.disorder.id !== "healthy").length;
  document.getElementById("healthyCount").textContent = analysisHistory.filter(item => item.disorder.id === "healthy").length;
}

function renderRecent() {
  const recent = document.getElementById("recentList");
  if (!analysisHistory.length) return;
  recent.innerHTML = analysisHistory.slice(0, 4).map(item => `
    <div class="recent-row">
      <span class="recent-row-icon">${item.disorder.id === "healthy" ? "✓" : "!"}</span>
      <div><strong>${item.disorder.name}</strong><br><small>${item.disorder.gene} · ${item.sequence.length} bases</small></div>
      <small>Genomic sequence</small>
      <small>${item.time.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}</small>
      <span class="recent-status ${item.disorder.id === "healthy" ? "" : "variant"}">${item.detail.status}</span>
    </div>
  `).join("");
}

function updateCharacterCount() {
  const count = cleanSequence(document.getElementById("sequenceInput").value).length;
  document.getElementById("characterCount").textContent = `${count} bases`;
}

document.querySelectorAll(".nav-item").forEach(button => {
  button.addEventListener("click", () => switchView(button.dataset.view));
});
document.querySelectorAll("[data-view-link]").forEach(button => {
  button.addEventListener("click", () => switchView(button.dataset.viewLink));
});
document.querySelectorAll("[data-open-analysis]").forEach(button => {
  button.addEventListener("click", () => switchView("analysis"));
});
document.getElementById("newAnalysisButton").addEventListener("click", () => switchView("analysis"));
document.getElementById("analyzeButton").addEventListener("click", analyzeSequence);
document.getElementById("sequenceInput").addEventListener("input", updateCharacterCount);
document.getElementById("clearButton").addEventListener("click", () => {
  document.getElementById("sequenceInput").value = "";
  document.getElementById("diseaseSelect").value = "auto";
  updateCharacterCount();
  document.getElementById("sequenceInput").focus();
});
document.querySelectorAll(".example-chip").forEach(button => {
  button.addEventListener("click", () => {
    const example = button.dataset.example;
    document.getElementById("sequenceInput").value = sequenceExamples[example];
    document.getElementById("diseaseSelect").value = example === "healthy" ? "healthy" : example;
    updateCharacterCount();
  });
});
document.getElementById("variantSearch").addEventListener("input", event => renderVariantTable(event.target.value));
document.getElementById("themeButton").addEventListener("click", () => document.body.classList.toggle("light-theme"));

renderDiseaseGrid();
renderVariantTable();
switchView("overview");

document.body.classList.add("loading-app");
window.addEventListener("load", () => {
  const loader = document.getElementById("pageLoader");
  const shell = document.querySelector(".app-shell");
  window.setTimeout(() => {
    loader.classList.add("done");
    shell.classList.add("ready");
    document.body.classList.remove("loading-app");
  }, 1050);
});
