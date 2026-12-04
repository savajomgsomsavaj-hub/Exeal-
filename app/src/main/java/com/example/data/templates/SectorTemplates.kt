package com.example.data.templates

import com.example.engine.FormulaEngine
import com.example.model.CellAlignment
import com.example.model.CellData
import com.example.model.CellFormat
import com.example.model.ChartType
import com.example.model.ConditionalOp
import com.example.model.ConditionalRule
import com.example.model.NumberFormatType
import com.example.model.SheetData
import com.example.model.Workbook
import java.util.UUID

data class SectorTemplate(
    val id: String,
    val sector: String,
    val categoryGroup: String,
    val title: String,
    val description: String,
    val defaultChartType: ChartType,
    val aiWorkflows: List<String>,
    val builder: () -> Workbook
)

object SectorTemplates {

    val allTemplates: List<SectorTemplate> by lazy {
        listOf(
            // 1. Banking
            template(
                id = "tpl_banking",
                sector = "Banking",
                group = "Financial",
                title = "Loan Portfolio & EMI Ledger",
                description = "Track loan principal, interest rates, PMT monthly EMIs, risk tiering, and total portfolio exposure.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Identify loans with highest EMI burden",
                    "Calculate stress-test impact if interest rates rise 1.5%",
                    "Summarize portfolio balance by risk status"
                ),
                sheetName = "Loans",
                headers = listOf("Account", "Borrower", "Principal", "Rate", "Months", "Monthly EMI", "Risk Tier"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("LN-101", "Apex Retail", "120000", "0.075", "60", "=-PMT(D2/12,E2,C2)", "=IF(C2>100000,\"High\",\"Standard\")"),
                    listOf("LN-102", "Vega Logistics", "85000", "0.068", "48", "=-PMT(D3/12,E3,C3)", "=IF(C3>100000,\"High\",\"Standard\")"),
                    listOf("LN-103", "Metro Clinic", "240000", "0.082", "84", "=-PMT(D4/12,E4,C4)", "=IF(C4>100000,\"High\",\"Standard\")"),
                    listOf("LN-104", "Green Farms", "48000", "0.062", "36", "=-PMT(D5/12,E5,C5)", "=IF(C5>100000,\"High\",\"Standard\")"),
                    listOf("LN-105", "Orbit Tech", "155000", "0.079", "60", "=-PMT(D6/12,E6,C6)", "=IF(C6>100000,\"High\",\"Standard\")")
                ),
                totalsRow = listOf("Total Portfolio", "=COUNTA(A2:A6)", "=SUM(C2:C6)", "=AVERAGE(D2:D6)", "=AVERAGE(E2:E6)", "=SUM(F2:F6)", "=COUNTIF(G2:G6,\"High\")"),
                conditionalRules = listOf(ConditionalRule("r_bank", "G2:G6", ConditionalOp.EQUALS, "High", "#FEF3C7", "#92400E"))
            ),
            // 2. Finance
            template(
                id = "tpl_finance",
                sector = "Finance",
                group = "Financial",
                title = "Capital Investment & NPV/IRR Model",
                description = "Evaluate multi-year cashflows with NPV, IRR, FV projections, and payback decision logic.",
                chartType = ChartType.LINE,
                aiWorkflows = listOf(
                    "Evaluate project viability using NPV and IRR",
                    "Sensitivity analysis on discount rate from 8% to 14%",
                    "Recommend capital allocation priority"
                ),
                sheetName = "Cashflows",
                headers = listOf("Period", "Inflow", "Outflow", "Net Cashflow", "Discounted", "Decision"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Year 0", "0", "150000", "=B2-C2", "=D2", "=IF(D2<0,\"Initial CapEx\",\"Inflow\")"),
                    listOf("Year 1", "52000", "12000", "=B3-C3", "=ROUND(D3/(1.1^1),2)", "=IF(D3>0,\"Positive\",\"Negative\")"),
                    listOf("Year 2", "68000", "14000", "=B4-C4", "=ROUND(D4/(1.1^2),2)", "=IF(D4>0,\"Positive\",\"Negative\")"),
                    listOf("Year 3", "84000", "15000", "=B5-C5", "=ROUND(D5/(1.1^3),2)", "=IF(D5>0,\"Positive\",\"Negative\")"),
                    listOf("Year 4", "96000", "16000", "=B6-C6", "=ROUND(D6/(1.1^4),2)", "=IF(D6>0,\"Positive\",\"Negative\")")
                ),
                totalsRow = listOf("NPV / IRR", "=SUM(B2:B6)", "=SUM(C2:C6)", "=SUM(D2:D6)", "=NPV(0.10,D3:D6)+D2", "=ROUND(IRR(D2:D6)*100,1)")
            ),
            // 3. Accounting
            template(
                id = "tpl_accounting",
                sector = "Accounting",
                group = "Financial",
                title = "General Ledger & Trial Balance",
                description = "Double-entry ledger tracking debits, credits, net balances, and automated balance verification.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Audit trial balance for debit/credit discrepancies",
                    "Categorize top operating expense accounts",
                    "Generate executive closing summary"
                ),
                sheetName = "TrialBalance",
                headers = listOf("Code", "Account Name", "Type", "Debit", "Credit", "Net Balance"),
                colFormats = mapOf(3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("1001", "Cash at Bank", "Asset", "84500", "12300", "=D2-E2"),
                    listOf("1200", "Accounts Receivable", "Asset", "42000", "8500", "=D3-E3"),
                    listOf("2001", "Accounts Payable", "Liability", "6000", "29400", "=D4-E4"),
                    listOf("4001", "Product Revenue", "Revenue", "0", "98000", "=E5-D5"),
                    listOf("5100", "Payroll & Ops", "Expense", "38200", "0", "=D6-E6")
                ),
                totalsRow = listOf("Totals", "=IF(ABS(D7-E7)<0.01,\"Balanced\",\"Review\")", "", "=SUM(D2:D6)", "=SUM(E2:E6)", "=SUM(F2:F6)")
            ),
            // 4. Personal Finance
            template(
                id = "tpl_personal_finance",
                sector = "Personal Finance",
                group = "Financial",
                title = "Monthly Budget & Savings Tracker",
                description = "Monitor income, planned vs actual expenses, savings rate, and 5-year FV wealth projection.",
                chartType = ChartType.DOUGHNUT,
                aiWorkflows = listOf(
                    "Find categories exceeding planned budget",
                    "Suggest ways to lift monthly savings rate to 25%",
                    "Project 5-year savings growth with FV"
                ),
                sheetName = "Budget",
                headers = listOf("Category", "Budget", "Actual", "Remaining", "Usage %", "Status"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Housing", "1650", "1650", "=B2-C2", "=C2/B2", "=IF(D2>=0,\"On Track\",\"Over\")"),
                    listOf("Groceries", "580", "620", "=B3-C3", "=C3/B3", "=IF(D3>=0,\"On Track\",\"Over\")"),
                    listOf("Utilities", "240", "215", "=B4-C4", "=C4/B4", "=IF(D4>=0,\"On Track\",\"Over\")"),
                    listOf("Transport", "260", "295", "=B5-C5", "=C5/B5", "=IF(D5>=0,\"On Track\",\"Over\")"),
                    listOf("Investments", "900", "950", "=B6-C6", "=C6/B6", "=IF(D6>=0,\"On Track\",\"Over\")")
                ),
                totalsRow = listOf("Monthly Total", "=SUM(B2:B6)", "=SUM(C2:C6)", "=SUM(D2:D6)", "=C7/B7", "=COUNTIF(F2:F6,\"Over\")"),
                conditionalRules = listOf(ConditionalRule("r_pf", "F2:F6", ConditionalOp.EQUALS, "Over", "#FEE2E2", "#991B1B"))
            ),
            // 5. Business
            template(
                id = "tpl_business",
                sector = "Business",
                group = "Business & Commerce",
                title = "Quarterly KPI & P&L Scorecard",
                description = "Track business revenue, COGS, operating margin, and quarterly growth targets.",
                chartType = ChartType.AREA,
                aiWorkflows = listOf(
                    "Analyze quarterly margin trends and anomalies",
                    "Forecast Q1 next-year revenue",
                    "Create executive P&L summary"
                ),
                sheetName = "PnL",
                headers = listOf("Quarter", "Revenue", "COGS", "Gross Profit", "OpEx", "Net Income", "Margin %"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Q1 2026", "145000", "58000", "=B2-C2", "49000", "=D2-E2", "=F2/B2"),
                    listOf("Q2 2026", "168000", "64000", "=B3-C3", "52000", "=D3-E3", "=F3/B3"),
                    listOf("Q3 2026", "182000", "69000", "=B4-C4", "54500", "=D4-E4", "=F4/B4"),
                    listOf("Q4 2026", "215000", "79000", "=B5-C5", "59000", "=D5-E5", "=F5/B5")
                ),
                totalsRow = listOf("Full Year", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=SUM(F2:F5)", "=F6/B6")
            ),
            // 6. Sales
            template(
                id = "tpl_sales",
                sector = "Sales",
                group = "Business & Commerce",
                title = "Sales Pipeline & Quota Attainment",
                description = "Monitor sales reps, closed revenue, quota targets, attainment %, and commission tiers.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Rank reps by quota attainment percentage",
                    "Calculate total commissions owed",
                    "Detect underperforming territories"
                ),
                sheetName = "Pipeline",
                headers = listOf("Rep", "Region", "Quota", "Closed Won", "Attainment", "Commission", "Tier"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("A. Patel", "West", "80000", "94500", "=D2/C2", "=ROUND(D2*0.08,2)", "=IF(E2>=1,\"Presidents Club\",\"Core\")"),
                    listOf("M. Chen", "East", "75000", "81200", "=D3/C3", "=ROUND(D3*0.07,2)", "=IF(E3>=1,\"Presidents Club\",\"Core\")"),
                    listOf("S. Verma", "Central", "70000", "62400", "=D4/C4", "=ROUND(D4*0.05,2)", "=IF(E4>=1,\"Presidents Club\",\"Core\")"),
                    listOf("L. Brooks", "North", "65000", "73800", "=D5/C5", "=ROUND(D5*0.07,2)", "=IF(E5>=1,\"Presidents Club\",\"Core\")")
                ),
                totalsRow = listOf("Team Total", "=COUNTA(A2:A5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=D6/C6", "=SUM(F2:F5)", "=COUNTIF(G2:G5,\"Presidents Club\")")
            ),
            // 7. Marketing
            template(
                id = "tpl_marketing",
                sector = "Marketing",
                group = "Business & Commerce",
                title = "Campaign ROI & ROAS Attribution",
                description = "Compare ad spend, clicks, conversions, CPA, and return on ad spend across channels.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Which channel delivers highest ROAS and lowest CPA?",
                    "Recommend budget reallocation across campaigns",
                    "Summarize conversion funnel performance"
                ),
                sheetName = "Campaigns",
                headers = listOf("Channel", "Spend", "Clicks", "Conversions", "Revenue", "CPA", "ROAS"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.NUMBER),
                rows = listOf(
                    listOf("Search Ads", "4800", "6200", "195", "21450", "=ROUND(B2/D2,2)", "=ROUND(E2/B2,2)"),
                    listOf("Social Video", "3600", "9400", "140", "13800", "=ROUND(B3/D3,2)", "=ROUND(E3/B3,2)"),
                    listOf("Email CRM", "950", "3100", "165", "16900", "=ROUND(B4/D4,2)", "=ROUND(E4/B4,2)"),
                    listOf("Partner Affiliates", "2200", "2800", "88", "9600", "=ROUND(B5/D5,2)", "=ROUND(E5/B5,2)")
                ),
                totalsRow = listOf("Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=ROUND(B6/D6,2)", "=ROUND(E6/B6,2)")
            ),
            // 8. Retail
            template(
                id = "tpl_retail",
                sector = "Retail",
                group = "Business & Commerce",
                title = "Store POS & Margin Performance",
                description = "Track SKU unit sales, retail price, store margin, and discount impact across store aisles.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Identify highest-margin product categories",
                    "Spot SKUs needing price or bundle adjustment",
                    "Build weekly store revenue visual"
                ),
                sheetName = "StoreSales",
                headers = listOf("SKU", "Department", "Units Sold", "Retail Price", "Unit Cost", "Sales Total", "Gross Margin"),
                colFormats = mapOf(3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Winter Jacket", "Apparel", "64", "129", "58", "=C2*D2", "=C2*(D2-E2)"),
                    listOf("Running Shoes", "Footwear", "92", "98", "44", "=C3*D3", "=C3*(D3-E3)"),
                    listOf("Smart Bottle", "Accessories", "145", "36", "14", "=C4*D4", "=C4*(D4-E4)"),
                    listOf("Canvas Tote", "Accessories", "210", "24", "8", "=C5*D5", "=C5*(D5-E5)")
                ),
                totalsRow = listOf("Store Total", "", "=SUM(C2:C5)", "", "", "=SUM(F2:F5)", "=SUM(G2:G5)")
            ),
            // 9. E-commerce
            template(
                id = "tpl_ecommerce",
                sector = "E-commerce",
                group = "Business & Commerce",
                title = "Online Store Orders & Return Rate",
                description = "Track online orders, average order value (AOV), shipping fees, returns, and net revenue.",
                chartType = ChartType.LINE,
                aiWorkflows = listOf(
                    "Analyze net revenue after shipping and returns",
                    "Find AOV trend across sales weeks",
                    "Recommend actions to lower return rate"
                ),
                sheetName = "Orders",
                headers = listOf("Week", "Orders", "Gross Sales", "Shipping Cost", "Refunds", "Net Revenue", "AOV"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Week 1", "310", "24800", "2170", "1120", "=C2-D2-E2", "=ROUND(C2/B2,2)"),
                    listOf("Week 2", "345", "28290", "2415", "980", "=C3-D3-E3", "=ROUND(C3/B3,2)"),
                    listOf("Week 3", "398", "33432", "2786", "1340", "=C4-D4-E4", "=ROUND(C4/B4,2)"),
                    listOf("Week 4", "442", "37570", "3094", "1190", "=C5-D5-E5", "=ROUND(C5/B5,2)")
                ),
                totalsRow = listOf("Month Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=SUM(F2:F5)", "=ROUND(C6/B6,2)")
            ),
            // 10. Restaurants
            template(
                id = "tpl_restaurants",
                sector = "Restaurants",
                group = "Business & Commerce",
                title = "Menu Engineering & Food Cost Sheet",
                description = "Calculate recipe food cost %, plate contribution margin, and menu star ratings.",
                chartType = ChartType.PIE,
                aiWorkflows = listOf(
                    "Which menu items have food cost above 32%?",
                    "Recommend menu price updates to improve margin",
                    "Visualize plate profit distribution"
                ),
                sheetName = "MenuCost",
                headers = listOf("Dish", "Plates Sold", "Menu Price", "Food Cost", "Food Cost %", "Plate Profit", "Class"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Truffle Pasta", "240", "22", "6.2", "=D2/C2", "=B2*(C2-D2)", "=IF(E2<0.30,\"Star\",\"Review\")"),
                    listOf("Grilled Salmon", "185", "28", "9.8", "=D3/C3", "=B3*(C3-D3)", "=IF(E3<0.30,\"Star\",\"Review\")"),
                    listOf("Woodfire Pizza", "390", "18", "4.1", "=D4/C4", "=B4*(C4-D4)", "=IF(E4<0.30,\"Star\",\"Review\")"),
                    listOf("Chef Salad", "160", "15", "3.9", "=D5/C5", "=B5*(C5-D5)", "=IF(E5<0.30,\"Star\",\"Review\")")
                ),
                totalsRow = listOf("Total", "=SUM(B2:B5)", "", "", "=AVERAGE(E2:E5)", "=SUM(F2:F5)", "=COUNTIF(G2:G5,\"Star\")")
            ),
            // 11. Education
            template(
                id = "tpl_education",
                sector = "Education",
                group = "Education & Health",
                title = "Student Mastery & Assessment Rubric",
                description = "Track weighted assignments, exam scores, grade letter formulas, and class proficiency stats.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Identify students needing extra tutoring",
                    "Compute average score by assessment type",
                    "Generate grade distribution chart"
                ),
                sheetName = "Gradebook",
                headers = listOf("Student", "Homework", "Midterm", "Final Exam", "Weighted Avg", "Grade", "Status"),
                rows = listOf(
                    listOf("Aarav K.", "92", "88", "94", "=ROUND(B2*0.25+C2*0.35+D2*0.4,1)", "=IFS(E2>=90,\"A\",E2>=80,\"B\",E2>=70,\"C\",TRUE,\"D\")", "=IF(E2>=70,\"Pass\",\"Support\")"),
                    listOf("Maya R.", "84", "79", "85", "=ROUND(B3*0.25+C3*0.35+D3*0.4,1)", "=IFS(E3>=90,\"A\",E3>=80,\"B\",E3>=70,\"C\",TRUE,\"D\")", "=IF(E3>=70,\"Pass\",\"Support\")"),
                    listOf("Liam T.", "68", "64", "71", "=ROUND(B4*0.25+C4*0.35+D4*0.4,1)", "=IFS(E4>=90,\"A\",E4>=80,\"B\",E4>=70,\"C\",TRUE,\"D\")", "=IF(E4>=70,\"Pass\",\"Support\")"),
                    listOf("Diya S.", "95", "91", "96", "=ROUND(B5*0.25+C5*0.35+D5*0.4,1)", "=IFS(E5>=90,\"A\",E5>=80,\"B\",E5>=70,\"C\",TRUE,\"D\")", "=IF(E5>=70,\"Pass\",\"Support\")")
                ),
                totalsRow = listOf("Class Avg", "=AVERAGE(B2:B5)", "=AVERAGE(C2:C5)", "=AVERAGE(D2:D5)", "=AVERAGE(E2:E5)", "", "=COUNTIF(G2:G5,\"Pass\")")
            ),
            // 12. Schools
            template(
                id = "tpl_schools",
                sector = "Schools",
                group = "Education & Health",
                title = "School Attendance & Classroom Budget",
                description = "Monitor grade-level attendance rates, enrolled students, and annual classroom supply allocation.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Highlight grades with attendance below 93%",
                    "Calculate per-student supply spending",
                    "Summarize school-wide enrollment"
                ),
                sheetName = "SchoolOps",
                headers = listOf("Grade", "Enrolled", "Avg Present", "Attendance %", "Supply Budget", "Spent", "Remaining"),
                colFormats = mapOf(3 to NumberFormatType.PERCENT, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Grade 1", "118", "112", "=C2/B2", "4200", "3650", "=E2-F2"),
                    listOf("Grade 2", "124", "116", "=C3/B3", "4400", "3980", "=E3-F3"),
                    listOf("Grade 3", "110", "105", "=C4/B4", "4100", "3420", "=E4-F4"),
                    listOf("Grade 4", "132", "121", "=C5/B5", "4800", "4510", "=E5-F5")
                ),
                totalsRow = listOf("School Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=C6/B6", "=SUM(E2:E5)", "=SUM(F2:F5)", "=SUM(G2:G5)")
            ),
            // 13. Colleges
            template(
                id = "tpl_colleges",
                sector = "Colleges",
                group = "Education & Health",
                title = "University Department Grants & Enrollment",
                description = "Track faculty headcount, credit hours, research grants, and student-to-faculty ratios.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Compare research grant funding per faculty member",
                    "Identify highest student-to-faculty ratio departments",
                    "Summarize university tuition & grant overview"
                ),
                sheetName = "Departments",
                headers = listOf("Department", "Students", "Faculty", "Ratio", "Grant Funding", "Tuition Rev", "Total Rev"),
                colFormats = mapOf(4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Computer Sci", "620", "28", "=ROUND(B2/C2,1)", "950000", "3720000", "=E2+F2"),
                    listOf("Biomedical", "410", "24", "=ROUND(B3/C3,1)", "1240000", "2665000", "=E3+F3"),
                    listOf("Business", "540", "22", "=ROUND(B4/C4,1)", "310000", "2970000", "=E4+F4"),
                    listOf("Civil Eng", "330", "19", "=ROUND(B5/C5,1)", "680000", "1980000", "=E5+F5")
                ),
                totalsRow = listOf("Campus Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=ROUND(B6/C6,1)", "=SUM(E2:E5)", "=SUM(F2:F5)", "=SUM(G2:G5)")
            ),
            // 14. Healthcare
            template(
                id = "tpl_healthcare",
                sector = "Healthcare",
                group = "Education & Health",
                title = "Outpatient Clinic Visits & Billing",
                description = "Monitor daily patient volume, insurance vs co-pay collections, and claim approval rates.",
                chartType = ChartType.LINE,
                aiWorkflows = listOf(
                    "Analyze claim collection rate across specialties",
                    "Spot bottlenecks in patient throughput",
                    "Forecast monthly clinic collections"
                ),
                sheetName = "ClinicOps",
                headers = listOf("Specialty", "Visits", "Billed", "Collected", "Collection %", "Avg Visit Fee"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Primary Care", "420", "75600", "70300", "=D2/C2", "=ROUND(C2/B2,2)"),
                    listOf("Cardiology", "185", "64750", "59100", "=D3/C3", "=ROUND(C3/B3,2)"),
                    listOf("Pediatrics", "310", "49600", "46800", "=D4/C4", "=ROUND(C4/B4,2)"),
                    listOf("Diagnostics", "260", "57200", "53400", "=D5/C5", "=ROUND(C5/B5,2)")
                ),
                totalsRow = listOf("Clinic Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=D6/C6", "=ROUND(C6/B6,2)")
            ),
            // 15. Hospitals
            template(
                id = "tpl_hospitals",
                sector = "Hospitals",
                group = "Education & Health",
                title = "Ward Bed Occupancy & Staffing Matrix",
                description = "Track inpatient bed capacity, occupied beds, occupancy %, nurse shifts, and capacity alerts.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Flag hospital wards above 88% occupancy",
                    "Check nurse-to-patient staffing ratios",
                    "Summarize emergency capacity availability"
                ),
                sheetName = "BedCapacity",
                headers = listOf("Ward", "Total Beds", "Occupied", "Available", "Occupancy %", "Nurses", "Alert"),
                colFormats = mapOf(4 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("ICU", "32", "29", "=B2-C2", "=C2/B2", "18", "=IF(E2>=0.88,\"Critical\",\"Normal\")"),
                    listOf("Surgical", "60", "49", "=B3-C3", "=C3/B3", "20", "=IF(E3>=0.88,\"Critical\",\"Normal\")"),
                    listOf("Maternity", "45", "34", "=B4-C4", "=C4/B4", "15", "=IF(E4>=0.88,\"Critical\",\"Normal\")"),
                    listOf("General Med", "90", "81", "=B5-C5", "=C5/B5", "24", "=IF(E5>=0.88,\"Critical\",\"Normal\")")
                ),
                totalsRow = listOf("Hospital Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=C6/B6", "=SUM(F2:F5)", "=COUNTIF(G2:G5,\"Critical\")"),
                conditionalRules = listOf(ConditionalRule("r_hosp", "G2:G5", ConditionalOp.EQUALS, "Critical", "#FEE2E2", "#991B1B"))
            ),
            // 16. Manufacturing
            template(
                id = "tpl_manufacturing",
                sector = "Manufacturing",
                group = "Operations & Supply",
                title = "Production Line Yield & OEE Tracker",
                description = "Track planned units, actual output, scrap defects, yield %, and unit manufacturing cost.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Identify production lines with scrap rate > 3%",
                    "Calculate cost of wasted units across lines",
                    "Recommend OEE improvement targets"
                ),
                sheetName = "Production",
                headers = listOf("Line", "Target Units", "Good Units", "Defects", "Yield %", "Line Cost", "Unit Cost"),
                colFormats = mapOf(4 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Line Alpha", "5000", "4880", "120", "=C2/B2", "42000", "=ROUND(F2/C2,2)"),
                    listOf("Line Beta", "4200", "3960", "240", "=C3/B3", "36500", "=ROUND(F3/C3,2)"),
                    listOf("Line Gamma", "6000", "5910", "90", "=C4/B4", "51000", "=ROUND(F4/C4,2)"),
                    listOf("Line Delta", "3500", "3395", "105", "=C5/B5", "29800", "=ROUND(F5/C5,2)")
                ),
                totalsRow = listOf("Plant Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=C6/B6", "=SUM(F2:F5)", "=ROUND(F6/C6,2)")
            ),
            // 17. HR
            template(
                id = "tpl_hr",
                sector = "HR",
                group = "Business & Commerce",
                title = "Headcount, Payroll & Attrition Sheet",
                description = "Manage department headcount, monthly salary cost, open roles, and attrition monitoring.",
                chartType = ChartType.PIE,
                aiWorkflows = listOf(
                    "Compare average compensation across departments",
                    "Identify highest attrition risk teams",
                    "Project annual payroll cost"
                ),
                sheetName = "Workforce",
                headers = listOf("Department", "Headcount", "Monthly Payroll", "Open Roles", "Exits (YTD)", "Attrition %", "Avg Salary"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 5 to NumberFormatType.PERCENT, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Engineering", "38", "342000", "5", "2", "=E2/B2", "=ROUND(C2/B2,0)"),
                    listOf("Sales", "24", "168000", "3", "3", "=E3/B3", "=ROUND(C3/B3,0)"),
                    listOf("Operations", "31", "170500", "2", "1", "=E4/B4", "=ROUND(C4/B4,0)"),
                    listOf("Customer Care", "19", "91200", "4", "3", "=E5/B5", "=ROUND(C5/B5,0)")
                ),
                totalsRow = listOf("Company Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=E6/B6", "=ROUND(C6/B6,0)")
            ),
            // 18. Agriculture
            template(
                id = "tpl_agriculture",
                sector = "Agriculture",
                group = "Operations & Supply",
                title = "Crop Yield, Irrigation & Harvest Profit",
                description = "Track acreage, harvest tonnage, market price, input costs, and net profit per acre.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Which crop yields the highest profit per acre?",
                    "Analyze fertilizer and irrigation cost efficiency",
                    "Forecast seasonal harvest revenue"
                ),
                sheetName = "Harvest",
                headers = listOf("Crop", "Acres", "Yield (Tons)", "Price/Ton", "Input Cost", "Gross Rev", "Profit/Acre"),
                colFormats = mapOf(3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Wheat", "85", "272", "245", "24000", "=C2*D2", "=ROUND((F2-E2)/B2,2)"),
                    listOf("Cotton", "60", "96", "1420", "41000", "=C3*D3", "=ROUND((F3-E3)/B3,2)"),
                    listOf("Soybean", "70", "175", "410", "26500", "=C4*D4", "=ROUND((F4-E4)/B4,2)"),
                    listOf("Corn", "50", "230", "210", "21500", "=C5*D5", "=ROUND((F5-E5)/B5,2)")
                ),
                totalsRow = listOf("Farm Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "", "=SUM(E2:E5)", "=SUM(F2:F5)", "=ROUND((F6-E6)/B6,2)")
            ),
            // 19. Transportation
            template(
                id = "tpl_transportation",
                sector = "Transportation",
                group = "Operations & Supply",
                title = "Fleet Fuel Efficiency & Route Cost",
                description = "Monitor fleet mileage, fuel consumed, cost per km, maintenance, and route profitability.",
                chartType = ChartType.LINE,
                aiWorkflows = listOf(
                    "Flag vehicles with poor fuel efficiency",
                    "Calculate total fleet operating cost per km",
                    "Recommend maintenance priority"
                ),
                sheetName = "Fleet",
                headers = listOf("Vehicle ID", "Route", "Distance (km)", "Fuel (L)", "Fuel Cost", "Maint Cost", "Cost/km"),
                colFormats = mapOf(4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("TRK-01", "North Corridor", "4820", "1446", "1880", "420", "=ROUND((E2+F2)/C2,2)"),
                    listOf("TRK-02", "Port Express", "5340", "1762", "2290", "650", "=ROUND((E3+F3)/C3,2)"),
                    listOf("TRK-03", "Metro Loop", "3190", "893", "1160", "280", "=ROUND((E4+F4)/C4,2)"),
                    listOf("VAN-04", "City Last-Mile", "2750", "495", "645", "190", "=ROUND((E5+F5)/C5,2)")
                ),
                totalsRow = listOf("Fleet Total", "", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=SUM(F2:F5)", "=ROUND((E6+F6)/C6,2)")
            ),
            // 20. Logistics
            template(
                id = "tpl_logistics",
                sector = "Logistics",
                group = "Operations & Supply",
                title = "Shipment SLA & Freight Dispatch",
                description = "Track carrier shipments, transit days, on-time SLA compliance, and freight cost per kg.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Compare carrier on-time delivery rates",
                    "Find lowest cost-per-kg freight lanes",
                    "Identify delayed shipments requiring action"
                ),
                sheetName = "Shipments",
                headers = listOf("Carrier", "Shipments", "On-Time", "SLA %", "Weight (kg)", "Freight Cost", "Cost/kg"),
                colFormats = mapOf(3 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("FastCargo", "145", "139", "=C2/B2", "18400", "22080", "=ROUND(F2/E2,2)"),
                    listOf("BlueLine Air", "68", "66", "=C3/B3", "5200", "19240", "=ROUND(F3/E3,2)"),
                    listOf("OceanLink", "42", "37", "=C4/B4", "34000", "18700", "=ROUND(F4/E4,2)"),
                    listOf("MetroVan", "210", "204", "=C5/B5", "9600", "11520", "=ROUND(F5/E5,2)")
                ),
                totalsRow = listOf("Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=C6/B6", "=SUM(E2:E5)", "=SUM(F2:F5)", "=ROUND(F6/E6,2)")
            ),
            // 21. Real Estate
            template(
                id = "tpl_real_estate",
                sector = "Real Estate",
                group = "Services & Public",
                title = "Rental Property Cashflow & Cap Rate",
                description = "Evaluate property purchase prices, monthly rent, expenses, NOI, and capitalization rate.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Rank properties by net cap rate",
                    "Identify properties with high expense ratio",
                    "Simulate 10% rent increase impact on NOI"
                ),
                sheetName = "Properties",
                headers = listOf("Property", "Value", "Monthly Rent", "Monthly Exp", "Annual NOI", "Cap Rate", "Rating"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Oak Apartments", "420000", "3450", "980", "=(C2-D2)*12", "=E2/B2", "=IF(F2>=0.065,\"Strong\",\"Hold\")"),
                    listOf("Pine Duplex", "310000", "2400", "720", "=(C3-D3)*12", "=E3/B3", "=IF(F3>=0.065,\"Strong\",\"Hold\")"),
                    listOf("Retail Suite B", "580000", "5100", "1450", "=(C4-D4)*12", "=E4/B4", "=IF(F4>=0.065,\"Strong\",\"Hold\")"),
                    listOf("Cedar Townhome", "275000", "2050", "640", "=(C5-D5)*12", "=E5/B5", "=IF(F5>=0.065,\"Strong\",\"Hold\")")
                ),
                totalsRow = listOf("Portfolio", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=E6/B6", "=COUNTIF(G2:G5,\"Strong\")")
            ),
            // 22. IT
            template(
                id = "tpl_it",
                sector = "IT",
                group = "Services & Public",
                title = "Cloud Infrastructure & SaaS License Audit",
                description = "Track cloud compute, SaaS seats, utilization %, idle spend, and optimization savings.",
                chartType = ChartType.DOUGHNUT,
                aiWorkflows = listOf(
                    "Identify underutilized SaaS licenses to reclaim",
                    "Estimate annual cloud cost savings",
                    "Visualize spend breakdown by IT stack"
                ),
                sheetName = "ITSpend",
                headers = listOf("Service", "Category", "Seats/Units", "Active", "Utilization", "Monthly Cost", "Potential Save"),
                colFormats = mapOf(4 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Cloud Compute", "Infra", "40", "36", "=D2/C2", "4800", "=ROUND(F2*(1-E2),2)"),
                    listOf("CRM Suite", "SaaS", "65", "49", "=D3/C3", "3250", "=ROUND(F3*(1-E3),2)"),
                    listOf("DevOps CI", "Tooling", "30", "28", "=D4/C4", "1350", "=ROUND(F4*(1-E4),2)"),
                    listOf("BI Dashboards", "Analytics", "50", "31", "=D5/C5", "2500", "=ROUND(F5*(1-E5),2)")
                ),
                totalsRow = listOf("IT Total", "", "=SUM(C2:C5)", "=SUM(D2:D5)", "=D6/C6", "=SUM(F2:F5)", "=SUM(G2:G5)")
            ),
            // 23. Construction
            template(
                id = "tpl_construction",
                sector = "Construction",
                group = "Operations & Supply",
                title = "BOQ Material Takeoff & Cost Variance",
                description = "Compare estimated vs actual material/labor quantities, unit costs, and project cost variance.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Highlight work packages over estimated budget",
                    "Calculate contingency buffer remaining",
                    "Generate site cost variance report"
                ),
                sheetName = "BOQ",
                headers = listOf("Work Item", "Est Qty", "Act Qty", "Unit Rate", "Est Cost", "Actual Cost", "Variance"),
                colFormats = mapOf(3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Concrete (m3)", "180", "192", "135", "=B2*D2", "=C2*D2", "=E2-F2"),
                    listOf("Rebar Steel (t)", "24", "23", "920", "=B3*D3", "=C3*D3", "=E3-F3"),
                    listOf("Electrical Rough", "1200", "1260", "28", "=B4*D4", "=C4*D4", "=E4-F4"),
                    listOf("Glass Facade", "340", "340", "210", "=B5*D5", "=C5*D5", "=E5-F5")
                ),
                totalsRow = listOf("BOQ Total", "", "", "", "=SUM(E2:E5)", "=SUM(F2:F5)", "=SUM(G2:G5)")
            ),
            // 24. Government
            template(
                id = "tpl_government",
                sector = "Government",
                group = "Services & Public",
                title = "Municipal Budget & Grant Utilization",
                description = "Audit public department allocations, disbursed funds, encumbrances, and compliance status.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Audit grant utilization rate across public departments",
                    "Identify unspent funds eligible for reallocation",
                    "Generate transparent fiscal summary"
                ),
                sheetName = "PublicFunds",
                headers = listOf("Program", "Allocated", "Disbursed", "Committed", "Available", "Utilized %", "Audit"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Public Transit", "850000", "640000", "120000", "=B2-C2-D2", "=(C2+D2)/B2", "=IF(E2>=0,\"Compliant\",\"Over\")"),
                    listOf("Clean Water", "620000", "510000", "65000", "=B3-C3-D3", "=(C3+D3)/B3", "=IF(E3>=0,\"Compliant\",\"Over\")"),
                    listOf("Public Parks", "240000", "175000", "30000", "=B4-C4-D4", "=(C4+D4)/B4", "=IF(E4>=0,\"Compliant\",\"Over\")"),
                    listOf("Digital Civic", "310000", "260000", "42000", "=B5-C5-D5", "=(C5+D5)/B5", "=IF(E5>=0,\"Compliant\",\"Over\")")
                ),
                totalsRow = listOf("Civic Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=(C6+D6)/B6", "=COUNTIF(G2:G5,\"Compliant\")")
            ),
            // 25. Project Management
            template(
                id = "tpl_project_mgmt",
                sector = "Project Management",
                group = "Services & Public",
                title = "Sprint Milestones & Resource Burn",
                description = "Track project tasks, planned vs actual hours, completion %, and schedule risk alerts.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Identify milestones at risk of budget overrun",
                    "Calculate overall project completion percentage",
                    "Suggest schedule recovery actions"
                ),
                sheetName = "Milestones",
                headers = listOf("Milestone", "Owner", "Est Hrs", "Logged Hrs", "Variance", "Done %", "Status"),
                colFormats = mapOf(5 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Discovery Spec", "Elena", "60", "56", "=C2-D2", "1.0", "=IF(D2<=C2,\"On Budget\",\"Over\")"),
                    listOf("Core API Build", "Rohan", "140", "158", "=C3-D3", "0.85", "=IF(D3<=C3,\"On Budget\",\"Over\")"),
                    listOf("Mobile UI", "Priya", "120", "104", "=C4-D4", "0.90", "=IF(D4<=C4,\"On Budget\",\"Over\")"),
                    listOf("QA & Launch", "Marcus", "80", "42", "=C5-D5", "0.55", "=IF(D5<=C5,\"On Budget\",\"Over\")")
                ),
                totalsRow = listOf("Project Total", "", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=AVERAGE(F2:F5)", "=COUNTIF(G2:G5,\"Over\")")
            ),
            // 26. Inventory
            template(
                id = "tpl_inventory",
                sector = "Inventory",
                group = "Operations & Supply",
                title = "Stock Control & Reorder Alert Sheet",
                description = "Monitor SKU on-hand quantities, reorder points, valuation, and automatic restock triggers.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "List all SKUs below reorder point",
                    "Calculate total inventory asset value",
                    "Recommend reorder quantities for low stock"
                ),
                sheetName = "Inventory",
                headers = listOf("SKU", "Item Name", "On Hand", "Reorder Pt", "Unit Cost", "Stock Value", "Reorder?"),
                colFormats = mapOf(4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("SKU-201", "Thermal Label Roll", "38", "50", "12", "=C2*E2", "=IF(C2<=D2,\"REORDER\",\"OK\")"),
                    listOf("SKU-202", "Barcode Scanner", "19", "15", "85", "=C3*E3", "=IF(C3<=D3,\"REORDER\",\"OK\")"),
                    listOf("SKU-203", "Kraft Box 12in", "140", "200", "1.8", "=C4*E4", "=IF(C4<=D4,\"REORDER\",\"OK\")"),
                    listOf("SKU-204", "Bubble Wrap 50m", "62", "40", "18", "=C5*E5", "=IF(C5<=D5,\"REORDER\",\"OK\")")
                ),
                totalsRow = listOf("Total Stock", "=COUNTA(A2:A5)", "=SUM(C2:C5)", "", "", "=SUM(F2:F5)", "=COUNTIF(G2:G5,\"REORDER\")"),
                conditionalRules = listOf(ConditionalRule("r_inv", "G2:G5", ConditionalOp.EQUALS, "REORDER", "#FEE2E2", "#991B1B"))
            ),
            // 27. Warehouse
            template(
                id = "tpl_warehouse",
                sector = "Warehouse",
                group = "Operations & Supply",
                title = "Warehouse Bay Capacity & Pick Speed",
                description = "Track aisle pallet capacity, utilization %, daily picks, and pick accuracy across zones.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Detect warehouse zones nearing full pallet capacity",
                    "Compare pick accuracy across zones",
                    "Optimize slotting for high-pick aisles"
                ),
                sheetName = "WarehouseZones",
                headers = listOf("Zone", "Max Pallets", "Used", "Free Slots", "Capacity %", "Daily Picks", "Accuracy %"),
                colFormats = mapOf(4 to NumberFormatType.PERCENT, 6 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Zone A - Fast", "240", "224", "=B2-C2", "=C2/B2", "680", "0.994"),
                    listOf("Zone B - Cold", "160", "118", "=B3-C3", "=C3/B3", "310", "0.988"),
                    listOf("Zone C - Bulk", "400", "352", "=B4-C4", "=C4/B4", "245", "0.991"),
                    listOf("Zone D - Returns", "120", "74", "=B5-C5", "=C5/B5", "115", "0.979")
                ),
                totalsRow = listOf("Facility Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=C6/B6", "=SUM(F2:F5)", "=AVERAGE(G2:G5)")
            ),
            // 28. Freelancers
            template(
                id = "tpl_freelancers",
                sector = "Freelancers",
                group = "Services & Public",
                title = "Client Retainers, Time Log & Tax Reserve",
                description = "Track billable hours, hourly rates, invoice totals, and 25% estimated tax set-aside.",
                chartType = ChartType.BAR,
                aiWorkflows = listOf(
                    "Identify highest effective hourly-rate client",
                    "Calculate quarterly tax reserve from invoices",
                    "Summarize unpaid vs paid client invoices"
                ),
                sheetName = "Invoices",
                headers = listOf("Client", "Project", "Hours", "Hourly Rate", "Invoice Amt", "Tax Reserve (25%)", "Status"),
                colFormats = mapOf(3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Nova Labs", "Mobile Audit", "28", "110", "=C2*D2", "=ROUND(E2*0.25,2)", "Paid"),
                    listOf("Pixel Studio", "Design System", "42", "95", "=C3*D3", "=ROUND(E3*0.25,2)", "Paid"),
                    listOf("FinEdge", "BI Dashboard", "34", "125", "=C4*D4", "=ROUND(E4*0.25,2)", "Sent"),
                    listOf("Local Cafe", "Menu Site", "16", "85", "=C5*D5", "=ROUND(E5*0.25,2)", "Sent")
                ),
                totalsRow = listOf("Totals", "", "=SUM(C2:C5)", "=AVERAGE(D2:D5)", "=SUM(E2:E5)", "=SUM(F2:F5)", "=COUNTIF(G2:G5,\"Paid\")")
            ),
            // 29. Hotel Management
            template(
                id = "tpl_hotel",
                sector = "Hotel Management",
                group = "Services & Public",
                title = "Room Occupancy, ADR & RevPAR Sheet",
                description = "Calculate hotel room occupancy %, Average Daily Rate (ADR), and Revenue Per Available Room (RevPAR).",
                chartType = ChartType.LINE,
                aiWorkflows = listOf(
                    "Which room tier generates the best RevPAR?",
                    "Recommend dynamic pricing adjustments for Deluxe rooms",
                    "Summarize total room revenue"
                ),
                sheetName = "HotelKPI",
                headers = listOf("Room Type", "Rooms", "Nights Sold (Mo)", "Capacity Nights", "Occupancy %", "ADR", "RevPAR"),
                colFormats = mapOf(4 to NumberFormatType.PERCENT, 5 to NumberFormatType.CURRENCY, 6 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Standard", "40", "980", "=B2*30", "=C2/D2", "135", "=ROUND(E2*F2,2)"),
                    listOf("Deluxe", "25", "585", "=B3*30", "=C3/D3", "195", "=ROUND(E3*F3,2)"),
                    listOf("Executive", "12", "240", "=B4*30", "=C4/D4", "285", "=ROUND(E4*F4,2)"),
                    listOf("Presidential", "4", "68", "=B5*30", "=C5/D5", "540", "=ROUND(E5*F5,2)")
                ),
                totalsRow = listOf("Hotel Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=C6/D6", "=AVERAGE(F2:F5)", "=ROUND(E6*F6,2)")
            ),
            // 30. Event Management
            template(
                id = "tpl_event",
                sector = "Event Management",
                group = "Services & Public",
                title = "Event Production Budget & Ticket Break-Even",
                description = "Plan event vendor costs, ticket tier sales, sponsorships, and net event profit.",
                chartType = ChartType.DOUGHNUT,
                aiWorkflows = listOf(
                    "Check which expense categories exceed estimate",
                    "Calculate event break-even attendee count",
                    "Summarize vendor cost breakdown"
                ),
                sheetName = "EventBudget",
                headers = listOf("Line Item", "Category", "Budget", "Actual", "Variance", "Paid %", "Vendor Status"),
                colFormats = mapOf(2 to NumberFormatType.CURRENCY, 3 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.PERCENT),
                rows = listOf(
                    listOf("Main Venue Hall", "Venue", "12000", "12000", "=C2-D2", "1.0", "Confirmed"),
                    listOf("AV & Stage", "Production", "6500", "7100", "=C3-D3", "0.75", "Confirmed"),
                    listOf("Catering (300 pax)", "F&B", "9600", "9150", "=C4-D4", "0.50", "Deposit"),
                    listOf("Keynote & Badges", "Program", "3400", "2980", "=C5-D5", "1.0", "Confirmed")
                ),
                totalsRow = listOf("Event Total", "", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=AVERAGE(F2:F5)", "=COUNTIF(G2:G5,\"Confirmed\")")
            ),
            // 31. Nonprofit Organizations
            template(
                id = "tpl_nonprofit",
                sector = "Nonprofit Organizations",
                group = "Services & Public",
                title = "Donor Grants & Program Impact Tracker",
                description = "Track donor grants, program expense ratio, beneficiaries served, and cost per impact.",
                chartType = ChartType.PIE,
                aiWorkflows = listOf(
                    "Analyze cost per beneficiary across programs",
                    "Check program-to-admin ratio efficiency",
                    "Generate donor impact summary report"
                ),
                sheetName = "Impact",
                headers = listOf("Program", "Grant Funds", "Program Spend", "Beneficiaries", "Remaining", "Cost/Person", "Status"),
                colFormats = mapOf(1 to NumberFormatType.CURRENCY, 2 to NumberFormatType.CURRENCY, 4 to NumberFormatType.CURRENCY, 5 to NumberFormatType.CURRENCY),
                rows = listOf(
                    listOf("Youth Literacy", "65000", "58400", "420", "=B2-C2", "=ROUND(C2/D2,2)", "Active"),
                    listOf("Community Meals", "48000", "44200", "1850", "=B3-C3", "=ROUND(C3/D3,2)", "Active"),
                    listOf("Mobile Health", "82000", "71500", "690", "=B4-C4", "=ROUND(C4/D4,2)", "Active"),
                    listOf("Clean Water Kit", "39000", "35100", "520", "=B5-C5", "=ROUND(C5/D5,2)", "Active")
                ),
                totalsRow = listOf("Impact Total", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)", "=ROUND(C6/D6,2)", "=COUNTA(A2:A5)")
            )
        )
    }

    val allSectors: List<String> by lazy { allTemplates.map { it.sector } }

    fun bySector(sector: String): SectorTemplate? =
        allTemplates.firstOrNull { it.sector.equals(sector, ignoreCase = true) }

    fun createWorkbookFromTemplate(template: SectorTemplate): Workbook {
        return FormulaEngine.recalculateWorkbook(template.builder())
    }

    private fun template(
        id: String,
        sector: String,
        group: String,
        title: String,
        description: String,
        chartType: ChartType,
        aiWorkflows: List<String>,
        sheetName: String,
        headers: List<String>,
        colFormats: Map<Int, NumberFormatType> = emptyMap(),
        rows: List<List<String>>,
        totalsRow: List<String>,
        conditionalRules: List<ConditionalRule> = emptyList()
    ): SectorTemplate {
        return SectorTemplate(
            id = id,
            sector = sector,
            categoryGroup = group,
            title = title,
            description = description,
            defaultChartType = chartType,
            aiWorkflows = aiWorkflows,
            builder = {
                val cells = LinkedHashMap<String, CellData>()
                headers.forEachIndexed { c, h ->
                    cells["0,$c"] = CellData(
                        rawInput = h,
                        isBold = true,
                        format = CellFormat(
                            bold = true,
                            bgColorHex = "#E7F5EC",
                            textColorHex = "#185C37",
                            hasBorder = true,
                            alignment = CellAlignment.CENTER
                        )
                    )
                }
                rows.forEachIndexed { rIdx, rowVals ->
                    val r = rIdx + 1
                    rowVals.forEachIndexed { c, v ->
                        val fmt = colFormats[c] ?: NumberFormatType.GENERAL
                        cells["$r,$c"] = CellData(
                            rawInput = v,
                            format = CellFormat(numberFormat = fmt)
                        )
                    }
                }
                val totalRowIdx = rows.size + 1
                totalsRow.forEachIndexed { c, v ->
                    if (v.isNotEmpty()) {
                        val fmt = colFormats[c] ?: NumberFormatType.GENERAL
                        cells["$totalRowIdx,$c"] = CellData(
                            rawInput = v,
                            isBold = true,
                            format = CellFormat(
                                bold = true,
                                bgColorHex = "#F0F4F1",
                                hasBorder = true,
                                numberFormat = fmt
                            )
                        )
                    }
                }
                val sheet = SheetData(
                    id = UUID.randomUUID().toString(),
                    name = sheetName,
                    rowCount = 35,
                    colCount = maxOf(12, headers.size + 2),
                    cells = cells,
                    frozenRows = 1,
                    conditionalRules = conditionalRules
                )
                Workbook(
                    id = UUID.randomUUID().toString(),
                    name = "$sector - $title",
                    sheets = listOf(sheet),
                    activeSheetIndex = 0,
                    updatedAt = System.currentTimeMillis(),
                    sector = sector
                )
            }
        )
    }
}
