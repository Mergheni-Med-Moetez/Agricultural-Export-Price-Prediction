# 📚 DOCUMENTATION COMPLÈTE - TUNISIAN EXPORT ANALYZER

## 🎯 Vue d'Ensemble du Projet

**Nom:** Tunisian Export Analyzer  
**Type:** Application JavaFX avec Intelligence Artificielle  
**Période de données:** 2000-2024  
**Produits analysés:** Huiles d'olive, Dattes, Poissons, Agrumes

---

## 📁 Architecture du Projet

```
exam 0.2/
├── MainApp.java                  → Point d'entrée (lance JavaFX)
├── model/                        → Modèles de données
│   ├── ExportRecord.java         → Représente une ligne CSV
│   └── PredictionResult.java     → Stocke une prédiction
├── service/                      → Logique métier
│   ├── CsvLoaderService.java          → Lecture du CSV
│   ├── StatisticsService.java         → Calculs statistiques
│   ├── PredictionService.java         → Prédictions (croissance moyenne)
│   ├── DJLPredictionService.java      → Prédictions ML (régression linéaire) 🆕
│   ├── RealTimePredictionService.java → Prix en temps réel
│   └── PdfExportService.java          → Export PDF
├── ai/                           → Intelligence artificielle
│   └── AIReportService.java      → Génération de rapports IA
└── ui/                           → Interface utilisateur
    └── MainView.java             → Interface JavaFX complète
```

---

## 1️⃣ MODÈLES DE DONNÉES (`model/`)

### `ExportRecord.java` - Représente une ligne du CSV

| Attribut | Type | Description | Exemple |
|----------|------|-------------|---------|
| `year` | `int` | Année d'exportation | 2024 |
| `product` | `String` | Nom du produit | "Huiles d'olive" |
| `valueMD` | `double` | Valeur en Million Dinars | 4858.9 |
| `quantityThousandTons` | `double` | Quantité en milliers de tonnes | 198.3 |

**Annotations Lombok utilisées:**
- `@Data` → Génère automatiquement getters, setters, toString(), equals(), hashCode()
- `@NoArgsConstructor` → Génère un constructeur vide
- `@AllArgsConstructor` → Génère un constructeur avec tous les paramètres

**Méthode:**
```java
public String toDisplayString()
// Retourne: "2024 - Huiles d'olive: 4858.9 MD"
```

---

### `PredictionResult.java` - Stocke une prédiction future

| Attribut | Type | Description |
|----------|------|-------------|
| `predictedYear` | `int` | Année prédite (2025, 2026...) |
| `product` | `String` | Nom du produit |
| `predictedValueMD` | `double` | Valeur prédite en MD |
| `predictedQuantityThousandTons` | `double` | Quantité prédite |
| `confidence` | `double` | Score de confiance (0.0 à 1.0) |
| `method` | `String` | Méthode utilisée |

---

## 2️⃣ SERVICE DE CHARGEMENT CSV (`CsvLoaderService.java`)

### Description
Ce service lit le fichier CSV depuis les ressources et le convertit en objets Java.

### Fonctions

#### `loadAllRecords()`
```java
public List<ExportRecord> loadAllRecords()
```
- **But:** Charger tous les enregistrements du fichier CSV
- **Retour:** Liste de 100 `ExportRecord`
- **Processus:**
  1. Ouvre le fichier `/data/exports_2000_2024.csv`
  2. Lit chaque ligne avec `BufferedReader`
  3. Appelle `parseLine()` pour chaque ligne
  4. Retourne la liste complète

#### `parseLine(String line)`
```java
private ExportRecord parseLine(String line)
```
- **But:** Convertir une ligne CSV en objet Java
- **Entrée:** `"2024,Huiles d'olive,4858.9,198.3"`
- **Sortie:** `ExportRecord(2024, "Huiles d'olive", 4858.9, 198.3)`
- **Processus:**
  1. Split par virgule → `["2024", "Huiles d'olive", "4858.9", "198.3"]`
  2. Parse chaque colonne au bon type
  3. Crée et retourne l'objet

#### `getUniqueProducts()`
```java
public List<String> getUniqueProducts()
```
- **But:** Obtenir la liste des produits distincts
- **Retour:** `["Huiles d'olive", "Dattes", "Poissons crustaces et mollusques", "Agrumes"]`

#### `getRecordsByProduct(String productName)`
```java
public List<ExportRecord> getRecordsByProduct(String productName)
```
- **But:** Filtrer les records par produit
- **Entrée:** `"Dattes"`
- **Retour:** 25 records (un par année) pour les Dattes

---

## 3️⃣ SERVICE STATISTIQUES (`StatisticsService.java`)

### Description
Ce service effectue tous les calculs statistiques sur les données d'exportation.

### Fonctions de Moyenne

#### `calculateAverageValue(List<ExportRecord> records)`
```java
public double calculateAverageValue(List<ExportRecord> records)
```
- **Formule:** `Σ(valueMD) / n`
- **Exemple:** Si 3 années avec 100, 200, 300 MD → Moyenne = 200 MD

#### `calculateAverageQuantity(List<ExportRecord> records)`
```java
public double calculateAverageQuantity(List<ExportRecord> records)
```
- **Formule:** `Σ(quantityThousandTons) / n`

---

### Fonctions Min/Max

#### `findMinValue(List<ExportRecord> records)`
```java
public ExportRecord findMinValue(List<ExportRecord> records)
```
- **But:** Trouver l'année avec la valeur minimale
- **Algorithme:** Parcourt tous les records, garde celui avec la plus petite valeur
- **Retour:** L'`ExportRecord` de la pire année

#### `findMaxValue(List<ExportRecord> records)`
```java
public ExportRecord findMaxValue(List<ExportRecord> records)
```
- **But:** Trouver l'année avec la valeur maximale
- **Retour:** L'`ExportRecord` de la meilleure année

---

### Fonctions de Total et Croissance

#### `calculateTotalValue(List<ExportRecord> records)`
```java
public double calculateTotalValue(List<ExportRecord> records)
```
- **Formule:** `Σ(valueMD)`

#### `calculateGrowthRate(...)`
```java
public double calculateGrowthRate(List<ExportRecord> records, String product, int fromYear, int toYear)
```
- **Formule:** `((valeurNouvelle - valeurAncienne) / valeurAncienne) × 100`
- **Exemple:** 
  - 2023 = 3812.9 MD, 2024 = 4858.9 MD
  - Croissance = ((4858.9 - 3812.9) / 3812.9) × 100 = **+27.4%**

#### `calculateYearlyEvolution(List<ExportRecord> records)`
```java
public Map<String, Double> calculateYearlyEvolution(List<ExportRecord> records)
```
- **But:** Calculer la croissance pour chaque paire d'années consécutives
- **Retour:** `{"2022-2023": -5.2, "2023-2024": +27.4, ...}`

---

### Fonction de Résumé

#### `generateStatisticsSummary(...)`
```java
public String generateStatisticsSummary(List<ExportRecord> records, String productName)
```
- **But:** Générer un rapport textuel complet
- **Contenu:**
  - Moyenne valeur et quantité
  - Total
  - Min/Max avec années
  - Évolution année par année

---

## 4️⃣ SERVICE DE PRÉDICTION (`PredictionService.java`)

### Description
Ce service prédit les valeurs futures d'exportation en utilisant le taux de croissance moyen.

### Méthode de Prédiction
```
Valeur Prédite = Dernière Valeur × (1 + Taux de Croissance Moyen / 100)
```

**Exemple:**
- Huile d'olive 2024 = 4858.9 MD
- Croissance moyenne = +15%
- Prédiction 2025 = 4858.9 × 1.15 = **5587.7 MD**

---

### Fonctions

#### `predictNextYear(...)`
```java
public PredictionResult predictNextYear(List<ExportRecord> records, int targetYear)
```
- **But:** Prédire la valeur pour une année spécifique
- **Processus:**
  1. Trier les records par année
  2. Calculer le taux de croissance moyen
  3. Appliquer au dernier record
  4. Calculer le score de confiance

#### `predictMultipleYears(...)`
```java
public List<PredictionResult> predictMultipleYears(List<ExportRecord> records, int startYear, int numberOfYears)
```
- **But:** Prédire plusieurs années (ex: 2025-2029)
- **Note:** La confiance diminue de 10% chaque année supplémentaire

#### `calculateAverageGrowthRate(List<ExportRecord> records)`
```java
private double calculateAverageGrowthRate(List<ExportRecord> records)
```
- **But:** Calculer la croissance moyenne historique
- **Formule:** Moyenne de toutes les croissances année par année

#### `calculateConfidence(List<ExportRecord> records)`
```java
private double calculateConfidence(List<ExportRecord> records)
```
- **But:** Évaluer la fiabilité de la prédiction
- **Logique:** Plus les données sont stables (faible écart-type), plus la confiance est élevée
- **Retour:** Score entre 0.3 et 1.0

#### `explainPrediction(PredictionResult prediction)`
```java
public String explainPrediction(PredictionResult prediction)
```
- **But:** Générer une explication textuelle de la prédiction

---

## 4.5️⃣ SERVICE DJL MACHINE LEARNING (`DJLPredictionService.java`) 🆕

### Description
Ce service utilise **DJL (Deep Java Library)** pour des prédictions basées sur le machine learning.
Il implémente une **régression linéaire** plus sophistiquée que la méthode de croissance moyenne.

### Technologie
- **DJL (Deep Java Library):** Bibliothèque Amazon pour le ML en Java
- **NDArray:** Tenseurs pour calculs numériques (comme NumPy)
- **PyTorch Engine:** Backend pour les opérations ML

### Méthode de Prédiction (Régression Linéaire)
```
y = mx + b
où:
  y = valeur prédite (MD)
  m = pente (tendance annuelle)
  x = année
  b = ordonnée à l'origine
```

**Formules:**
```
slope (m) = Σ((x - x̄)(y - ȳ)) / Σ((x - x̄)²)
intercept (b) = ȳ - m × x̄
```

### Avantages vs Croissance Moyenne

| Aspect | Croissance Moyenne | DJL Régression Linéaire |
|--------|-------------------|-------------------------|
| Méthode | Moyenne des croissances consécutives | Best-fit line sur toutes les données |
| Stabilité | Sensible aux outliers | Plus stable |
| Confiance | Écart-type des croissances | R² (coefficient de détermination) |

---

### Fonctions

#### `DJLPredictionService()` (Constructeur)
```java
public DJLPredictionService()
```
- **But:** Initialiser DJL et vérifier disponibilité
- **Fallback:** Utilise `PredictionService` si DJL non disponible

#### `trainModel(List<ExportRecord> records)`
```java
public void trainModel(List<ExportRecord> records)
```
- **But:** Entraîner le modèle de régression linéaire
- **Processus:**
  1. Convertir années et valeurs en NDArrays
  2. Calculer la moyenne de x et y
  3. Calculer la pente et l'ordonnée à l'origine
  4. Stocker les paramètres du modèle

#### `predictNextYear(...)`
```java
public PredictionResult predictNextYear(List<ExportRecord> records, int targetYear)
```
- **But:** Prédire la valeur pour une année spécifique
- **Processus:**
  1. Entraîner le modèle sur les données historiques
  2. Appliquer la formule: `y = mx + b`
  3. Calculer R² pour la confiance

#### `predictMultipleYears(...)`
```java
public List<PredictionResult> predictMultipleYears(List<ExportRecord> records, int startYear, int numberOfYears)
```
- **But:** Prédire plusieurs années (2025-2029)
- **Note:** Confiance diminue de 5% par année supplémentaire

#### `calculateRSquared(List<ExportRecord> records)`
```java
private double calculateRSquared(List<ExportRecord> records)
```
- **But:** Calculer le coefficient de détermination R²
- **Formule:** `R² = 1 - (SS_res / SS_tot)`
- **Interprétation:**
  - R² = 1.0 → modèle parfait
  - R² = 0.8 → 80% de variance expliquée
  - R² < 0.5 → modèle faible

#### `isAvailable()`
```java
public boolean isAvailable()
```
- **Retour:** `true` si DJL est correctement initialisé

---

## 5️⃣ SERVICE PRÉDICTION TEMPS RÉEL (`RealTimePredictionService.java`)

### Description
Ce service calcule le prix estimé du jour pour chaque produit basé sur les données historiques.

### Classe Interne `TodayPrice`
```java
public static class TodayPrice {
    String product;      // Nom du produit
    double price;        // Prix en TND/kg ou TND/L
    String unit;         // "TND/kg" ou "TND/L"
    double dailyChange;  // Variation quotidienne (%)
    boolean isUp;        // Tendance haussière?
}
```

---

### Fonctions

#### `getTodayPrice(String productName)`
```java
public TodayPrice getTodayPrice(String productName)
```
- **But:** Calculer le prix estimé d'aujourd'hui
- **Processus:**
  1. Charger les données historiques
  2. Calculer le prix par kg du dernier record
  3. Appliquer la croissance journalière
  4. Retourner le prix avec sa tendance

#### `getAllTodayPrices()`
```java
public TodayPrice[] getAllTodayPrices()
```
- **But:** Obtenir les prix du jour pour tous les produits
- **Retour:** Tableau de 4 `TodayPrice`

#### `calculatePricePerKg(ExportRecord record)`
```java
private double calculatePricePerKg(ExportRecord record)
```
- **Formule:** `valueMD / quantityThousandTons` = TND/kg
- **Explication:** 
  - 1 MD = 1,000,000 TND
  - 1 Thousand Tons = 1,000,000 kg
  - Les millions s'annulent → resultat en TND/kg

#### `getUnit(String productName)`
```java
public String getUnit(String productName)
```
- **Retour:** `"TND/L"` pour huile d'olive, `"TND/kg"` pour autres

#### `getShortName(String productName)`
```java
public String getShortName(String productName)
```
- **Retour:** Nom court avec emoji (ex: "🫒 Olive Oil")

---

## 6️⃣ SERVICE IA (`AIReportService.java`)

### Description
Ce service génère des rapports d'analyse de marché intelligents en utilisant l'IA (Ollama).

### Technologie
- **LangChain4j:** Framework Java pour l'IA
- **Ollama:** Serveur IA local (llama3.2)
- **Fallback:** Rapport template si IA non disponible

---

### Fonctions

#### `AIReportService()` (Constructeur)
```java
public AIReportService()
```
- **But:** Initialiser la connexion à Ollama
- **URL:** `http://localhost:11434`
- **Modèle:** `llama3.2`
- **Timeout:** 120 secondes

#### `generateMarketReport(...)`
```java
public String generateMarketReport(List<ExportRecord> records, List<PredictionResult> predictions, String productName)
```
- **But:** Générer un rapport d'analyse de marché
- **Logique:** Si IA disponible → rapport IA, sinon → rapport template

#### `generateAIReport(...)`
```java
private String generateAIReport(...)
```
- **But:** Générer le rapport via Ollama
- **Processus:**
  1. Préparer les données en texte
  2. Créer un prompt structuré
  3. Envoyer à l'IA
  4. Retourner la réponse

**Exemple de prompt:**
```
You are an economic analyst specializing in Tunisian exports.
Based on the following data, write a brief market analysis...
Include: trend summary, best/worst years, predictions comment, recommendation
```

#### `generateTemplateReport(...)`
```java
private String generateTemplateReport(...)
```
- **But:** Générer un rapport simple sans IA
- **Contenu:** Statistiques formatées, tendance simple, recommandation basique

#### `isAIAvailable()`
```java
public boolean isAIAvailable()
```
- **Retour:** `true` si Ollama est connecté

---

## 7️⃣ INTERFACE UTILISATEUR (`MainView.java`)

### Description
Interface JavaFX moderne avec dashboard, graphiques, tableaux et export PDF.

### Structure de l'UI
```
┌─────────────────────────────────────────────────────────────┐
│  SIDEBAR (320px)          │  CONTENT AREA                   │
│  ─────────────────        │  ─────────────────────────────  │
│  🔹 Prix en temps réel    │  📊 Cartes statistiques         │
│  🔹 Sélection produit     │  ─────────────────────────────  │
│  🔹 Boutons actions       │  📑 Onglets:                    │
│                           │    - Dashboard (graphiques)      │
│                           │    - Raw Data (tableau)          │
│                           │    - AI Analysis (rapport)       │
└─────────────────────────────────────────────────────────────┘
```

---

### Fonctions d'Initialisation

#### `show(Stage primaryStage)`
- **But:** Point d'entrée - affiche la fenêtre principale
- **Taille:** 1200 × 800 pixels

#### `initializeServices()`
- **But:** Initialise tous les services (CSV, Stats, Prediction, AI)

#### `loadData()`
- **But:** Charge toutes les données depuis le CSV

---

### Fonctions de Construction UI

#### `createSidebar()`
- **Crée:** Barre latérale avec prix live, sélection produit, boutons

#### `createContentArea()`
- **Crée:** Zone principale avec 3 onglets dans un TabPane

#### `createStatsCards()`
- **Crée:** 3 cartes: Total Value, Avg Growth, Best Year

#### `createDashboardTab()`
- **Crée:** 
  - LineChart pour les tendances
  - BarChart pour les prédictions
  - TableView pour les détails de prédiction

#### `createDataTab()`
- **Crée:** Tableau avec toutes les données brutes

#### `createAnalysisTab()`
- **Crée:** WebView pour le rapport IA + bouton Export PDF

---

### Fonctions de Mise à Jour

#### `updateDashboard()`
- **But:** Rafraîchir toute l'interface selon le produit sélectionné

#### `updateLivePrices()`
- **But:** Actualiser le panneau des prix en temps réel

#### `updateChartsAndTable(records)`
- **But:** Mettre à jour les graphiques avec les nouvelles données

#### `updatePredictionView(history)`
- **But:** Mettre à jour le graphique des prédictions

---

### Fonctions d'Action

#### `generateAIReport()`
- **But:** Générer et afficher le rapport IA
- **Processus:**
  1. Afficher "Loading..."
  2. Générer le rapport en arrière-plan (Thread)
  3. Convertir en HTML
  4. Afficher dans WebView

#### `convertToHtml(...)`
- **But:** Convertir le rapport texte en HTML formaté
- **Inclut:** Tableaux, styles, statistiques visuelles

#### `exportToPdf()`
- **But:** Exporter le rapport en fichier PDF
- **Utilise:** FileChooser pour sélectionner l'emplacement

---

## 📅 TIMELINE DU PROJET

| Phase | Durée | Fichiers | Description |
|-------|-------|----------|-------------|
| **1. Préparation Dataset** | 1-2 jours | `exports_2000_2024.csv` | Extraction des données depuis screenshots INS et Excel |
| **2. Modèles de Données** | 0.5 jour | `ExportRecord.java`, `PredictionResult.java` | Classes avec Lombok |
| **3. Service CSV** | 0.5 jour | `CsvLoaderService.java` | Lecture et parsing du CSV |
| **4. Service Statistiques** | 1 jour | `StatisticsService.java` | Calculs (moyenne, min, max, croissance) |
| **5. Service Prédiction** | 1 jour | `PredictionService.java` | Prédictions 2025-2029 |
| **6. Service Temps Réel** | 0.5 jour | `RealTimePredictionService.java` | Prix du jour |
| **7. Service IA** | 1-2 jours | `AIReportService.java` | Intégration Ollama/LangChain4j |
| **8. Interface UI** | 2-3 jours | `MainView.java`, `style.css` | Dashboard JavaFX complet |
| **9. Export PDF** | 0.5 jour | `PdfExportService.java` | Génération PDF |
| **10. Tests & Démo** | 1 jour | `demo vid.mp4` | Tests finaux et vidéo de démonstration |

**Durée totale estimée: 8-12 jours**

---

## 🛠️ Technologies Utilisées

| Technologie | Version | Utilisation |
|-------------|---------|-------------|
| Java | 21+ | Langage principal |
| JavaFX | 21 | Interface graphique |
| Maven | - | Gestion des dépendances |
| Lombok | - | Réduction du boilerplate |
| **DJL** | **0.25.0** | **Machine Learning (régression linéaire)** 🆕 |
| **PyTorch** | **2.1.1** | **Backend ML pour DJL** 🆕 |
| LangChain4j | 0.27.1 | Framework IA (génération texte) |
| Ollama | - | Serveur IA local (llama3.2) |
| OpenCSV | 5.9 | Lecture du fichier CSV |
| iText | 7.2.5 | Génération PDF |

---

## ▶️ Comment Exécuter

### Option 1: Maven
```powershell
cd "H:\FAC sesame\1ere cycle ing\S1\JAVA\exam 0.1"
mvn javafx:run
```

### Option 2: IntelliJ IDEA
1. Ouvrir `MainApp.java`
2. Clic droit → Run 'MainApp.main()'

---

## 📝 Auteur

**Projet universitaire - Sesame**  
**Cours:** Programmation Orientée Objet (Java)  
**Semestre:** S1 - 1ère année cycle ingénieur

---

