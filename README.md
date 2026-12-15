# GeneEditX – CRISPR-Based Editing Tool for Genetic Disorders

A professional web-based genomic intelligence platform for DNA mutation analysis and genetic disorder research. GeneEditX provides an educational interface for exploring genetic variants, modeling pathogenic impact, and reviewing clinically relevant genetic conditions.

![Helix Genomic Intelligence](https://img.shields.io/badge/Genomic-Intelligence-blue)
![License](https://img.shields.io/badge/license-MIT-green)
![JavaScript](https://img.shields.io/badge/JavaScript-ES6+-yellow)

## 🧬 Features

### Core Functionality
- **DNA Sequence Analysis**: Analyze DNA sequences to identify genetic variants and mutations
- **Variant Detection**: Automatic detection of pathogenic patterns in DNA sequences
- **Reference Database**: Built-in library of genetic disorders including:
  - Sickle Cell Disease (HBB gene)
  - Beta Thalassemia (HBB gene)
  - Cystic Fibrosis (CFTR gene)
  - Duchenne Muscular Dystrophy (DMD gene)
- **Analysis History**: Track and review recent sequence analyses
- **Report Export**: Download detailed genomic analysis reports

### User Interface
- **Modern Dashboard**: Overview page with analysis statistics and activity tracking
- **Responsive Design**: Optimized for desktop, tablet, and mobile devices
- **Dark/Light Theme**: Toggle between color themes for comfortable viewing
- **Interactive Visualizations**: Animated DNA helix and mutation markers
- **Intuitive Navigation**: Easy-to-use sidebar with clear section indicators

### Educational Resources
- **Research Section**: Curated information on precision editing and genomic therapies
- **Clinical Context**: Important disclaimers about genetic interpretation
- **Editing Constraints**: Information on current research areas and limitations

## 🚀 Getting Started

### Prerequisites
- A modern web browser (Chrome, Firefox, Safari, Edge)
- No additional dependencies or installations required

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/rmanthra22723-netizen/gene_edit_-x.git
   cd gene_edit_-x
   ```

2. **Open the application**
   Simply open `index.html` in your web browser, or use a local server:
   ```bash
   # Using Python 3
   python -m http.server 8000
   
   # Using Node.js (if you have http-server installed)
   npx http-server
   ```

3. **Access the application**
   Navigate to `http://localhost:8000` in your browser

## 📖 Usage Guide

### Analyzing a DNA Sequence

1. Navigate to the **Sequence Analysis** section
2. Select a target condition from the dropdown (or choose "Auto detect")
3. Paste your DNA sequence into the text area
4. Click **Analyze Sequence** to process the data
5. Review the results including:
   - Detected variant
   - Gene locus information
   - Mutation type
   - Precision and stability estimates
   - Off-target risk assessment

### Using Example Sequences

Click on the example chips below the input field to load pre-configured sequences:
- **Healthy**: Reference sequence without pathogenic mutations
- **Sickle Cell**: Sequence with HBB missense mutation
- **Cystic Fibrosis**: Sequence with CFTR deletion variant

### Exporting Reports

After analysis, click **Export Report** to download a detailed text file containing:
- Condition information
- Gene and locus details
- Mutation analysis
- Precision metrics
- Full sequence data

### Browsing the Variant Library

1. Go to the **Variant Library** section
2. Use the search bar to filter by condition name or gene
3. Click the arrow icon on any variant to load it into the analyzer

## 🏗️ Project Structure

```
gene_edit_-x/
├── index.html          # Main HTML structure
├── app.js              # Application logic and interactivity
├── style.css           # Styling and responsive design
├── assets/             # SVG assets and visual resources
│   ├── helix-field.svg
│   └── mutation-grid.svg
├── README.md           # Project documentation
└── .gitignore          # Git ignore rules
```

## 🛠️ Technologies Used

- **HTML5**: Semantic markup and structure
- **CSS3**: Custom properties, animations, grid/flexbox layouts
- **JavaScript (ES6+)**: Vanilla JavaScript for all functionality
- **No Frameworks**: Pure, lightweight implementation for maximum compatibility

## 🎨 Design Highlights

- **Custom CSS Variables**: Consistent theming with easy color customization
- **Smooth Animations**: Loading states, transitions, and micro-interactions
- **Responsive Grid Layouts**: Adaptive design for all screen sizes
- **Accessibility**: ARIA labels and semantic HTML for screen readers
- **Performance**: Minimal dependencies for fast load times

## 📊 Supported Genetic Disorders

| Disorder | Gene | Chromosome | Variant Type |
|----------|------|------------|--------------|
| Healthy Variant | HBB | Chr 11 | Reference |
| Sickle Cell | HBB | Chr 11 | Missense |
| Beta Thalassemia | HBB | Chr 11 | Frameshift |
| Cystic Fibrosis | CFTR | Chr 7 | Deletion |
| Duchenne MD | DMD | X chromosome | Exon variant |

## ⚠️ Disclaimer

**Educational Use Only**

This application is designed for educational and research purposes only. Genetic interpretation requires clinical validation and should never replace diagnosis by a qualified professional. Always consult with certified geneticists and healthcare providers for medical decisions.

## 🔧 Customization

### Adding New Genetic Disorders

Edit the `disorders` array in `app.js`:

```javascript
const disorders = [
  {
    id: "your-disorder-id",
    name: "Disorder Name",
    gene: "Gene Symbol",
    locus: "Chromosome Location",
    pattern: "DNA_PATTERN_TO_MATCH",
    accent: "#color",
    tint: "#background-color",
    label: "Variant Type"
  }
];
```

### Modifying Color Themes

Update CSS variables in `style.css`:

```css
:root {
  --ink: #162333;
  --muted: #728095;
  --navy: #0a1b2b;
  --teal: #18a7a4;
  /* ... add or modify variables */
}
```

## 🤝 Contributing

Contributions are welcome! Please follow these guidelines:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📝 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 🙏 Acknowledgments

- Designed for educational genomic research
- Inspired by advances in CRISPR gene editing technology
- Built with modern web standards for accessibility and performance

## 📞 Contact

For questions, suggestions, or issues, please open an issue on GitHub or contact the repository maintainer.

---

**Note**: This is an educational tool. For actual genetic testing and medical diagnosis, please consult with qualified healthcare professionals and accredited genetic testing laboratories.
