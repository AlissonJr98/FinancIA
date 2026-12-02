package com.financia.app.core.util

import com.financia.app.data.model.AiExtractedTransaction
import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.TransactionCategory
import java.text.Normalizer
import java.util.Locale

/**
 * Parser inteligente para linguagem natural (fala ou texto) no Lançamento IA.
 * Filtra palavras de enchimento, verbos, valores, meios de pagamento e bancos
 * para extrair apenas o nome limpo do produto/serviço, o valor e a categoria automática.
 */
object SmartEntryParser {

    private val combiningDiacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalizeForMatch(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return combiningDiacriticsRegex.replace(decomposed, "").trim()
    }

    /**
     * Remove frases introdutórias, valores monetários, parcelas, bancos e formas de pagamento,
     * deixando apenas o nome limpo do produto/serviço comprado ou conta paga.
     */
    fun extractProductTitle(rawInput: String, isIncome: Boolean = false): String {
        var text = rawInput
            .replace("\n", " ")
            .replace(Regex("""[“”"']"""), " ")
            .trim()

        // 1. Remove menções de parcelamento (ex: "parcelado em 12x", "em 6 vezes", "10x")
        text = text.replace(
            Regex("""(?i)\b(?:parcelad[oa]s?\s*(?:em\s*)?)?\d{1,3}\s*(?:x|vezes|parcelas?)\b"""),
            " "
        )
        text = text.replace(Regex("""(?i)\b(?:parcelad[oa]s?|a\s+vista|à\s+vista)\b"""), " ")

        // 2. Remove valores monetários completos (ex: "por R$ 45,90", "de 50 reais e 20 centavos", "R$120", "45,90 reais")
        text = text.replace(
            Regex("""(?i)(?:\b(?:por|de|no\s+valor\s+de|valor\s+de|custou|foi|deu|total\s+de)\s+)?(?:r\$\s*)?\d+(?:[.,]\d{1,2})?\s*(?:reais|real|conto|contos|pila)(?:\s+e\s+\d{1,2}\s*centavos?)?"""),
            " "
        )
        text = text.replace(
            Regex("""(?i)(?:\b(?:por|de|no\s+valor\s+de|custou|foi|deu)\s+)?r\$\s*\d+(?:[.,]\d{1,2})?"""),
            " "
        )
        text = text.replace(
            Regex("""(?i)\b(?:por|de|custou|foi|deu)\s+\d+(?:[.,]\d{1,2})?\b"""),
            " "
        )
        text = text.replace(Regex("""\b\d+(?:[.,]\d{1,2})?\b"""), " ")
        text = text.replace(Regex("""(?i)r\$"""), " ")

        // 3. Remove formas de pagamento e bancos com preposições anteriores
        text = text.replace(
            Regex(
                """(?i)\b(?:no|na|pelo|pela|via|com|em|do|da)?\s*(?:cart[aã]o\s+de\s+cr[eé]dito|cart[aã]o\s+de\s+d[eé]bito|cart[aã]o\s+cr[eé]dito|cart[aã]o\s+d[eé]bito|cart[aã]o|cr[eé]dito|d[eé]bito|pix|dinheiro|esp[eé]cie|boleto|transfer[eê]ncia|vr|va|vale\s+refei[cç][aã]o|vale\s+alimenta[cç][aã]o)\b"""
            ),
            " "
        )
        text = text.replace(
            Regex(
                """(?i)\b(?:no|na|pelo|pela|do|da)?\s*(?:nubank|nu\s+bank|banco\s+inter|inter|ita[uú]|bradesco|santander|banco\s+do\s+brasil|caixa|c6\s*bank|c6|picpay|pic\s+pay|mercado\s+pago|conta\s+conjunta|conta\s+do\s+casal)\b"""
            ),
            " "
        )

        // 4. Remove verbos de fala, sujeitos e expressões temporais
        text = text.replace(
            Regex(
                """(?i)\b(?:eu\s+)?(?:acabei\s+de\s+|fui\s+|estou\s+|t[oô]\s+)?(?:comprar|comprando|comprei|gastar|gastando|gastei|pagar|pagando|paguei|receber|recebendo|recebi|ganhar|ganhando|ganhei|registrar|registra|anotar|anota|lan[cç]ar|lan[cç]a|colocar|coloca|botar|bota|adicionar|adiciona)\b"""
            ),
            " "
        )
        text = text.replace(
            Regex(
                """(?i)\b(?:eu|hoje|ontem|agora|aqui|a[ií]|deste\s+m[eê]s|desse\s+m[eê]s|este\s+m[eê]s|esse\s+m[eê]s|no\s+valor|o\s+valor|valor|total|reais|real|centavos?|uma\s+compra|compra|gasto|despesa|lan[cç]amento|dinheiro)\b"""
            ),
            " "
        )

        // 5. Normaliza espaços e remove pontuação nas extremidades
        text = text
            .replace(Regex("""[,;:.!?/\\-]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // 6. Remove artigos e preposições soltos apenas do início e do fim (mantendo internas como "pão de queijo" ou "fone de ouvido")
        val edgeStopWords = setOf(
            "o", "a", "os", "as", "um", "uma", "uns", "umas",
            "de", "do", "da", "dos", "das", "no", "na", "nos", "nas",
            "num", "numa", "em", "por", "para", "pra", "pro", "com", "e", "que", "foi", "deu", "custou"
        )
        val tokens = text.split(" ").filter { it.isNotBlank() }.toMutableList()
        while (tokens.isNotEmpty() && normalizeForMatch(tokens.first()) in edgeStopWords) {
            tokens.removeAt(0)
        }
        while (tokens.isNotEmpty() && normalizeForMatch(tokens.last()) in edgeStopWords) {
            tokens.removeAt(tokens.lastIndex)
        }

        val cleaned = tokens.joinToString(" ").trim()
        if (cleaned.isBlank()) {
            return if (isIncome) "Receita" else "Despesa"
        }
        return cleaned.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale("pt", "BR")) else ch.toString()
        }.take(60)
    }

    /**
     * Limpeza defensiva sobre o título retornado pela IA: se o modelo ainda devolveu
     * uma frase completa com verbos/valores da fala, filtra automaticamente para deixar só o produto.
     */
    fun cleanAiTitle(aiTitle: String, originalInput: String, isIncome: Boolean = false): String {
        val trimmed = aiTitle.trim()
        if (trimmed.isBlank()) {
            return extractProductTitle(originalInput, isIncome)
        }
        val norm = normalizeForMatch(trimmed)
        val looksLikeRawSpeech = Regex(
            """\b(comprei|gastei|paguei|recebi|ganhei|anota|registra|reais|r\$|no pix|no cartao|parcelado)\b"""
        ).containsMatchIn(norm) || trimmed.length > 55

        return if (looksLikeRawSpeech) {
            extractProductTitle(trimmed, isIncome)
        } else {
            trimmed.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale("pt", "BR")) else ch.toString()
            }.take(60)
        }
    }

    /**
     * Detecta automaticamente a categoria mais provável com base no produto/serviço descrito.
     */
    fun detectCategory(text: String): TransactionCategory {
        val norm = normalizeForMatch(text)
        if (norm.isBlank()) return TransactionCategory.OUTROS

        fun containsAny(vararg keywords: String): Boolean = keywords.any { kw ->
            if (kw.contains(" ")) {
                norm.contains(kw)
            } else if (kw.length <= 4) {
                Regex("""\b${Regex.escape(kw)}\b""").containsMatchIn(norm)
            } else {
                Regex("""\b${Regex.escape(kw)}""").containsMatchIn(norm)
            }
        }

        return when {
            containsAny(
                "renegociacao", "acordo", "fatura", "anuidade"
            ) -> TransactionCategory.RENEGOCIACAO

            containsAny(
                "emprestimo", "financiamento", "consignado", "prestacao"
            ) -> TransactionCategory.EMPRESTIMOS

            containsAny(
                "conta de agua", "conta de luz", "agua", "luz", "energia", "enel", "cemig",
                "copel", "sabesp", "internet", "wifi", "fibra", "aluguel", "condominio",
                "gas", "botijao", "iptu", "diarista", "faxina", "reforma", "lampada", "chuveiro",
                "geladeira", "fogao", "maquina de lavar", "moveis", "sofa", "colchao"
            ) -> TransactionCategory.MORADIA

            containsAny(
                "supermercado", "mercado", "atacadao", "assai", "carrefour", "extra", "acougue",
                "hortifruti", "sacolao", "feira", "padaria", "confeitaria", "ifood", "rappi",
                "restaurante", "lanchonete", "pizzaria", "hamburgueria", "churrascaria", "cafeteria",
                "almoco", "jantar", "lanche", "cafe", "pao", "queijo", "presunto", "leite",
                "arroz", "feijao", "macarrao", "carne", "frango", "peixe", "ovo", "fruta",
                "verdura", "legume", "pizza", "hamburguer", "burger", "sushi", "pastel",
                "coxinha", "esfiha", "tapioca", "marmita", "marmitex", "acai", "sorvete",
                "chocolate", "bolo", "doce", "biscoito", "bolacha", "salgado", "salgadinho",
                "refrigerante", "coca", "suco", "cerveja", "vinho", "bebida", "whey",
                "suplemento", "creatina", "comida", "refeicao"
            ) -> TransactionCategory.ALIMENTACAO

            containsAny(
                "uber", "99", "taxi", "gasolina", "etanol", "diesel", "combustivel", "posto",
                "onibus", "metro", "trem", "passagem", "bilhete", "estacionamento", "pedagio",
                "ipva", "licenciamento", "mecanico", "oficina", "pneu", "oleo", "revisao",
                "lava jato", "lavagem", "bateria carro", "multa"
            ) -> TransactionCategory.TRANSPORTE

            containsAny(
                "farmacia", "drogaria", "drogasil", "raia", "pague menos", "remedio",
                "medicamento", "dipirona", "paracetamol", "ibuprofeno", "antibiotico",
                "vitamina", "pomada", "xarope", "medico", "consulta", "dentista", "ortodontia",
                "psicologo", "terapia", "fisioterapia", "exame", "laboratorio", "hospital",
                "clinica", "plano de saude", "unimed", "amil", "sulamerica", "academia",
                "smartfit", "pilates", "crossfit", "oculos", "lente"
            ) -> TransactionCategory.SAUDE

            containsAny(
                "netflix", "spotify", "prime video", "amazon prime", "youtube", "disney",
                "hbo", "max", "globoplay", "paramount", "apple tv", "icloud", "google one",
                "chatgpt", "assinatura", "plano celular", "recarga", "vivo", "claro", "tim", "oi"
            ) -> TransactionCategory.ASSINATURAS

            containsAny(
                "cinema", "ingresso", "teatro", "show", "bar", "balada", "viagem", "hotel",
                "pousada", "airbnb", "jogo", "game", "steam", "playstation", "xbox",
                "nintendo", "parque", "festa", "aniversario", "churrasco", "passeio", "praia"
            ) -> TransactionCategory.LAZER

            containsAny(
                "curso", "faculdade", "universidade", "escola", "colegio", "mensalidade escolar",
                "livro", "apostila", "caderno", "caneta", "lapis", "mochila escolar", "papelaria",
                "material escolar", "udemy", "alura", "ingles", "pos graduacao", "matricula"
            ) -> TransactionCategory.EDUCACAO

            containsAny(
                "roupa", "camisa", "camiseta", "blusa", "calca", "jeans", "short", "bermuda",
                "vestido", "saia", "jaqueta", "casaco", "moletom", "cueca", "calcinha", "meia",
                "sapato", "tenis", "sandalia", "chinelo", "havaianas", "bota", "bolsa", "mochila",
                "carteira", "cinto", "relogio", "perfume", "maquiagem", "batom", "cosmetico",
                "shampoo", "condicionador", "sabonete", "desodorante", "creme", "protetor solar",
                "barbeiro", "barbearia", "cabeleireiro", "salao", "manicure", "pedicure",
                "celular", "smartphone", "iphone", "samsung", "fone", "headset", "carregador",
                "cabo", "capinha", "pelicula", "mouse", "teclado", "notebook", "computador",
                "monitor", "tv", "televisao", "tablet", "impressora", "pendrive", "ssd",
                "presente", "brinquedo", "shopping", "shopee", "mercado livre", "amazon",
                "shein", "magazine", "magalu", "casas bahia", "renner", "riachuelo", "zara",
                "aliexpress", "loja", "pet shop", "racao", "areia gato"
            ) -> TransactionCategory.COMPRAS

            containsAny(
                "salario", "holerite", "decimo terceiro", "ferias", "adiantamento", "vale"
            ) -> TransactionCategory.SALARIO

            containsAny(
                "freela", "freelance", "bico", "servico prestado", "comissao", "venda"
            ) -> TransactionCategory.FREELANCE

            containsAny(
                "investimento", "cdb", "tesouro", "acao", "acoes", "fii", "dividendo",
                "rendimento", "poupanca", "cripto", "bitcoin"
            ) -> TransactionCategory.INVESTIMENTOS

            else -> TransactionCategory.OUTROS
        }
    }

    /**
     * Detecta o banco/conta mencionado na fala, se houver.
     */
    fun detectBankAccount(text: String): String? {
        val norm = normalizeForMatch(text)
        return when {
            norm.contains("nubank") || norm.contains("nu bank") -> BankAccountOption.NUBANK.label
            norm.contains("inter") -> BankAccountOption.INTER.label
            norm.contains("itau") -> BankAccountOption.ITAU.label
            norm.contains("bradesco") -> BankAccountOption.BRADESCO.label
            norm.contains("santander") -> BankAccountOption.SANTANDER.label
            norm.contains("banco do brasil") -> BankAccountOption.BB.label
            norm.contains("caixa") -> BankAccountOption.CAIXA.label
            norm.contains("c6") -> BankAccountOption.C6.label
            norm.contains("picpay") || norm.contains("pic pay") -> BankAccountOption.PICPAY.label
            norm.contains("mercado pago") -> BankAccountOption.MERCADO_PAGO.label
            norm.contains("conta conjunta") || norm.contains("conta casal") -> BankAccountOption.CONTA_CASAL.label
            norm.contains("dinheiro") || norm.contains("especie") -> BankAccountOption.CARTEIRA.label
            else -> null
        }
    }

    /**
     * Extração heurística completa (offline/fallback) de frase falada ou digitada.
     */
    fun parseHeuristic(input: String): AiExtractedTransaction {
        val norm = normalizeForMatch(input)
        val installmentRegex = Regex("""(\d{1,3})\s*(?:x|vezes|parcelas?)""", RegexOption.IGNORE_CASE)
        val installmentMatch = installmentRegex.find(input)
        val installmentCount = installmentMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 360) ?: 1

        val textWithoutInstallments = if (installmentMatch != null) {
            input.removeRange(installmentMatch.range)
        } else input

        val numberRegex = Regex("""(\d+(?:[.,]\d{1,2})?)""")
        val matchedAmount = numberRegex.findAll(textWithoutInstallments)
            .mapNotNull { it.value.replace(",", ".").toDoubleOrNull() }
            .maxOrNull() ?: 0.0

        val isIncome = listOf(
            "recebi", "ganhei", "salario", "renda", "freela", "freelance",
            "dividendo", "pix recebido", "transferencia recebida"
        ).any { norm.contains(it) }

        val isDebt = listOf(
            "emprestimo", "financiamento", "consignado", "renegociacao", "acordo", "parcelamento de fatura"
        ).any { norm.contains(it) }

        val isFixedBill = Regex(
            """\b(conta de agua|conta de luz|agua|luz|energia|internet|aluguel|condominio|gas|botijao|iptu|fixo|fixa|mensal)\b"""
        ).containsMatchIn(norm)

        val cleanedTitle = extractProductTitle(input, isIncome = isIncome)
        val titleCategory = detectCategory(cleanedTitle)
        val categoryEnum = if (titleCategory != TransactionCategory.OUTROS) {
            titleCategory
        } else {
            detectCategory(input)
        }

        val expenseNature = when {
            isDebt -> ExpenseNature.DEBT.name
            isFixedBill -> ExpenseNature.FIXED.name
            else -> categoryEnum.defaultNature.name
        }

        val paymentMethod = when {
            (installmentCount > 1 && !isDebt) || norm.contains("credito") || norm.contains("cartao") -> "Cartão de Crédito"
            isDebt || isFixedBill || norm.contains("boleto") -> "Boleto"
            norm.contains("debito") -> "Cartão de Débito"
            norm.contains("dinheiro") || norm.contains("especie") -> "Dinheiro"
            else -> "Pix"
        }

        val detectedAccount = detectBankAccount(input) ?: BankAccountOption.NUBANK.label

        return AiExtractedTransaction(
            title = cleanedTitle,
            amount = matchedAmount,
            type = if (isIncome) "INCOME" else "EXPENSE",
            category = categoryEnum.label,
            paymentMethod = paymentMethod,
            accountName = detectedAccount,
            notes = if (!cleanedTitle.equals(input.trim(), ignoreCase = true)) {
                "Fala original: \"${input.trim()}\""
            } else {
                ""
            },
            isRecurring = isFixedBill,
            installmentCount = installmentCount,
            expenseNature = expenseNature
        )
    }
}
