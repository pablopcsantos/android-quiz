package br.com.androidquiz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ImportFormatTest {
    @Test fun legacyHrppFormat() {
        val q = QuestionParser.parse("""[{"numero":1,"temas":["Neurologia"],"tipo":"objetiva","pergunta":"Pergunta","opcoes":["A","B","C"],"gabarito":"Opção C"}]""")
        assertEquals(1, q.size)
        assertEquals(2, q[0].answer)
        assertEquals("Neurologia", q[0].subjects.single())
    }
    @Test fun supportedVariants() {
        val q = QuestionParser.parse("""{"questions":[{"question":"Example","options":["First","Second"],"answer":2}]}""")
        assertEquals(1, q[0].answer)
    }
    @Test fun invalidAnswerRejected() {
        assertThrows(BankFormatException::class.java) {
            QuestionParser.parse("""[{"pergunta":"P","opcoes":["A","B"],"gabarito":"D"}]""")
        }
    }
}
