package com.example.data

import com.example.model.CbseSubject
import com.example.model.FormulaItem

object CbseCatalog {

    val chaptersBySubject: Map<String, List<String>> = mapOf(
        CbseSubject.SCIENCE.label to listOf(
            "Chemical Reactions and Equations",
            "Acids, Bases and Salts",
            "Metals and Non-metals",
            "Carbon and its Compounds",
            "Life Processes",
            "Control and Coordination",
            "How do Organisms Reproduce?",
            "Heredity",
            "Light – Reflection and Refraction",
            "The Human Eye and the Colourful World",
            "Electricity",
            "Magnetic Effects of Electric Current",
            "Our Environment",
        ),
        CbseSubject.MATHEMATICS.label to listOf(
            "Real Numbers",
            "Polynomials",
            "Pair of Linear Equations in Two Variables",
            "Quadratic Equations",
            "Arithmetic Progressions",
            "Triangles",
            "Coordinate Geometry",
            "Introduction to Trigonometry",
            "Some Applications of Trigonometry",
            "Circles",
            "Areas Related to Circles",
            "Surface Areas and Volumes",
            "Statistics",
            "Probability",
        ),
        CbseSubject.SOCIAL_SCIENCE.label to listOf(
            // History: India and the Contemporary World – II
            "History: The Rise of Nationalism in Europe",
            "History: Nationalism in India",
            "History: The Making of a Global World",
            "History: The Age of Industrialisation",
            "History: Print Culture and the Modern World",
            // Geography: Contemporary India – II
            "Geography: Resources and Development",
            "Geography: Forest and Wildlife Resources",
            "Geography: Water Resources",
            "Geography: Agriculture",
            "Geography: Minerals and Energy Resources",
            "Geography: Manufacturing Industries",
            "Geography: Lifelines of National Economy",
            // Political Science: Democratic Politics – II
            "Civics: Power Sharing",
            "Civics: Federalism",
            "Civics: Gender, Religion and Caste",
            "Civics: Political Parties",
            "Civics: Outcomes of Democracy",
            // Economics: Understanding Economic Development
            "Economics: Development",
            "Economics: Sectors of the Indian Economy",
            "Economics: Money and Credit",
            "Economics: Globalisation and the Indian Economy",
            "Economics: Consumer Rights",
        ),
        CbseSubject.ENGLISH.label to listOf(
            // First Flight (Prose)
            "First Flight: A Letter to God",
            "First Flight: Nelson Mandela – Long Walk to Freedom",
            "First Flight: Two Stories about Flying",
            "First Flight: From the Diary of Anne Frank",
            "First Flight: Glimpses of India",
            "First Flight: Mijbil the Otter",
            "First Flight: Madam Rides the Bus",
            "First Flight: The Sermon at Benares",
            "First Flight: The Proposal",
            // First Flight (Poems)
            "Poem: Dust of Snow",
            "Poem: Fire and Ice",
            "Poem: A Tiger in the Zoo",
            "Poem: How to Tell Wild Animals",
            "Poem: The Ball Poem",
            "Poem: Amanda!",
            "Poem: The Trees",
            "Poem: Fog",
            "Poem: The Tale of Custard the Dragon",
            "Poem: For Anne Gregory",
            // Footprints Without Feet (Supplementary Reader)
            "Footprints: A Triumph of Surgery",
            "Footprints: The Thief's Story",
            "Footprints: The Midnight Visitor",
            "Footprints: A Question of Trust",
            "Footprints: Footprints Without Feet",
            "Footprints: The Making of a Scientist",
            "Footprints: The Necklace",
            "Footprints: Bholi",
            "Footprints: The Book That Saved the Earth",
            // Grammar & Writing
            "Grammar: Tenses, Modals & Subject-Verb Concord",
            "Grammar: Reported Speech & Determiners",
            "Writing: Formal Letters & Analytical Paragraph",
        ),
    )

    val coreFormulas: List<FormulaItem> = listOf(
        // Physics / Science
        FormulaItem(
            id = "ohm_law",
            title = "Ohm's Law",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Electricity",
            expression = "V = I × R",
            summary = "At constant temperature, potential difference across a conductor is directly proportional to current.",
            variableKey = "V: Potential Difference (V) | I: Current (A) | R: Resistance (Ω)"
        ),
        FormulaItem(
            id = "electric_power",
            title = "Electric Power & Joule Heating",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Electricity",
            expression = "P = V × I = I²R = V² / R\nH = I² × R × t",
            summary = "Rate of electrical energy consumption and heat produced in a resistor over time t.",
            variableKey = "P: Power (W) | H: Heat (J) | t: Time (s)"
        ),
        FormulaItem(
            id = "resistors_combo",
            title = "Resistors in Series & Parallel",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Electricity",
            expression = "Series: Rₛ = R₁ + R₂ + R₃\nParallel: 1/Rₚ = 1/R₁ + 1/R₂ + 1/R₃",
            summary = "Equivalent resistance in series (current constant) vs parallel (voltage constant) circuits.",
            variableKey = "Rₛ: Series Total (Ω) | Rₚ: Parallel Total (Ω)"
        ),
        FormulaItem(
            id = "mirror_formula",
            title = "Spherical Mirror Formula & Magnification",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Light – Reflection and Refraction",
            expression = "1/f = 1/v + 1/u\nm = h'/h = -v/u",
            summary = "Relates focal length, image distance, and object distance using the New Cartesian Sign Convention.",
            variableKey = "f: Focal length | v: Image distance | u: Object distance | m: Magnification"
        ),
        FormulaItem(
            id = "lens_formula",
            title = "Lens Formula & Power of Lens",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Light – Reflection and Refraction",
            expression = "1/f = 1/v - 1/u\nP = 1 / f(in meters)",
            summary = "Thin lens equation and optical power measured in Dioptres (D).",
            variableKey = "P: Power (D) | f: Focal length (m) | m = v/u"
        ),
        FormulaItem(
            id = "snell_law",
            title = "Snell's Law of Refraction",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Light – Reflection and Refraction",
            expression = "n₂₁ = sin(i) / sin(r) = v₁ / v₂",
            summary = "Ratio of sine of angle of incidence to sine of angle of refraction is constant for a pair of media.",
            variableKey = "i: Angle of incidence | r: Angle of refraction | n: Refractive index"
        ),
        // Chemistry / Science
        FormulaItem(
            id = "photosynthesis_eq",
            title = "Photosynthesis Balanced Equation",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Life Processes",
            expression = "6CO₂ + 12H₂O —(Chlorophyll, Sunlight)→ C₆H₁₂O₆ + 6O₂ + 6H₂O",
            summary = "Autotrophic conversion of carbon dioxide and water into glucose and oxygen.",
            variableKey = "Reactants: CO₂, H₂O | Product: Glucose (C₆H₁₂O₆)"
        ),
        FormulaItem(
            id = "chlor_alkali",
            title = "Chlor-Alkali Process",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Acids, Bases and Salts",
            expression = "2NaCl(aq) + 2H₂O(l) —(Electricity)→ 2NaOH(aq) + Cl₂(g) + H₂(g)",
            summary = "Electrolysis of brine solution yielding sodium hydroxide, chlorine at anode, and hydrogen at cathode.",
            variableKey = "Brine: Aqueous NaCl | Alkali: NaOH"
        ),
        FormulaItem(
            id = "baking_soda_heat",
            title = "Thermal Decomposition of Baking Soda",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Acids, Bases and Salts",
            expression = "2NaHCO₃ —(Heat)→ Na₂CO₃ + H₂O + CO₂↑",
            summary = "Heating sodium hydrogen carbonate releases CO₂ gas, making cakes soft and spongy.",
            variableKey = "NaHCO₃: Baking soda | Na₂CO₃: Sodium carbonate"
        ),
        FormulaItem(
            id = "esterification_eq",
            title = "Esterification Reaction",
            subject = CbseSubject.SCIENCE.label,
            chapter = "Carbon and its Compounds",
            expression = "CH₃COOH + C₂H₅OH —(Conc. H₂SO₄)→ CH₃COOC₂H₅ + H₂O",
            summary = "Ethanoic acid reacts with ethanol in the presence of acid catalyst to form sweet-smelling ethyl ethanoate.",
            variableKey = "Ester: CH₃COOC₂H₅ | Catalyst: Conc. H₂SO₄"
        ),
        // Mathematics
        FormulaItem(
            id = "quadratic_formula",
            title = "Quadratic Formula & Discriminant",
            subject = CbseSubject.MATHEMATICS.label,
            chapter = "Quadratic Equations",
            expression = "x = (-b ± √(b² - 4ac)) / 2a\nD = b² - 4ac",
            summary = "Finds roots of ax² + bx + c = 0. D > 0 gives 2 real distinct roots; D = 0 gives equal roots.",
            variableKey = "a ≠ 0 | D: Discriminant"
        ),
        FormulaItem(
            id = "ap_nth_sum",
            title = "Arithmetic Progression (nth Term & Sum)",
            subject = CbseSubject.MATHEMATICS.label,
            chapter = "Arithmetic Progressions",
            expression = "aₙ = a + (n - 1)d\nSₙ = (n/2)[2a + (n - 1)d] = (n/2)(a + l)",
            summary = "Calculates any term and the sum of the first n terms of an AP.",
            variableKey = "a: First term | d: Common difference | n: Terms | l: Last term"
        ),
        FormulaItem(
            id = "trig_identities",
            title = "Fundamental Trigonometric Identities",
            subject = CbseSubject.MATHEMATICS.label,
            chapter = "Introduction to Trigonometry",
            expression = "sin²θ + cos²θ = 1\n1 + tan²θ = sec²θ\n1 + cot²θ = cosec²θ",
            summary = "Core Pythagorean identities valid for 0° ≤ θ ≤ 90°.",
            variableKey = "sin θ = P/H | cos θ = B/H | tan θ = P/B"
        ),
        FormulaItem(
            id = "coordinate_geom",
            title = "Distance & Section Formula",
            subject = CbseSubject.MATHEMATICS.label,
            chapter = "Coordinate Geometry",
            expression = "d = √[(x₂ - x₁)² + (y₂ - y₁)²]\nP(x, y) = ((m₁x₂ + m₂x₁)/(m₁ + m₂), (m₁y₂ + m₂y₁)/(m₁ + m₂))",
            summary = "Distance between two points and internal division in ratio m₁ : m₂.",
            variableKey = "Midpoint when m₁ = m₂: ((x₁+x₂)/2, (y₁+y₂)/2)"
        ),
        FormulaItem(
            id = "surface_volume",
            title = "Cone, Cylinder & Sphere Mensuration",
            subject = CbseSubject.MATHEMATICS.label,
            chapter = "Surface Areas and Volumes",
            expression = "Cone: CSA = πrl, V = (1/3)πr²h, l = √(r² + h²)\nSphere: SA = 4πr², V = (4/3)πr³",
            summary = "Essential curved surface areas and volumes for combination-of-solids board problems.",
            variableKey = "r: Radius | h: Height | l: Slant height"
        ),
        FormulaItem(
            id = "stats_mode_median",
            title = "Grouped Data: Median & Mode",
            subject = CbseSubject.MATHEMATICS.label,
            chapter = "Statistics",
            expression = "Median = l + [((n/2) - cf) / f] × h\nMode = l + [(f₁ - f₀) / (2f₁ - f₀ - f₂)] × h",
            summary = "Computes central tendency from grouped frequency distribution tables.",
            variableKey = "l: Lower limit | h: Class size | cf: Cumulative freq | Empirical: 3 Median = Mode + 2 Mean"
        ),
    )
}
