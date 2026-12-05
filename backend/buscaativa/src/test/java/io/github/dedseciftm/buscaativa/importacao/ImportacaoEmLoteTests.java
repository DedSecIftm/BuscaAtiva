package io.github.dedseciftm.buscaativa.importacao;

import static io.github.dedseciftm.buscaativa.importacao.RequisicoesDeImportacao.FIM;
import static io.github.dedseciftm.buscaativa.importacao.RequisicoesDeImportacao.INICIO;
import static io.github.dedseciftm.buscaativa.importacao.RequisicoesDeImportacao.importacao;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import io.github.dedseciftm.buscaativa.model.Responsavel;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.ErroDaImportacaoRepository;
import io.github.dedseciftm.buscaativa.repository.FrequenciaImportadaRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Tarefa 10: validação, registro da importação e relatório. Cada teste é desfeito ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "secretaria@escola.com", roles = "USER")
@Transactional
class ImportacaoEmLoteTests {

	private static final Object[] CABECALHO = { "Turma", "ID SIMADE", "Estudante", "% de presença", "Faltas" };

	private static final String TURMA = "1º EM REG 1 - 2079040";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private AlunoRepository alunos;

	@Autowired
	private ResponsavelRepository responsaveis;

	@Autowired
	private FrequenciaImportadaRepository frequencias;

	@Autowired
	private ErroDaImportacaoRepository erros;

	@Test
	void gravaAImportacaoComAsFrequenciasEOsErros() throws Exception {
		var arquivo = planilha(CABECALHO, new Object[] { TURMA, 1d, "Ana", "75,5", 9d },
				new Object[] { "texto solto", 2d, "Bruno", "90", 1d });

		var resposta = mvc.perform(importacao(xlsx(arquivo)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.nomeArquivo").value("frequencia.xlsx"))
			.andExpect(jsonPath("$.usuario").value("secretaria@escola.com"))
			.andExpect(jsonPath("$.periodoInicio").value(INICIO))
			.andExpect(jsonPath("$.periodoFim").value(FIM))
			.andExpect(jsonPath("$.totalDeLinhas").value(2))
			.andExpect(jsonPath("$.linhasValidas").value(1))
			.andExpect(jsonPath("$.linhasComErro").value(1))
			.andReturn()
			.getResponse()
			.getContentAsString();
		var id = UUID.fromString(JsonPath.read(resposta, "$.id"));

		var frequencia = frequencias.findAll().getFirst();
		assertEquals(id, frequencia.getImportacao().getId());
		assertEquals("1", frequencia.getAluno().getIdDoAluno());
		assertEquals(0, new BigDecimal("75.5").compareTo(frequencia.getPercentualPresenca()));
		assertEquals(9, frequencia.getFaltas());
		assertEquals(1, frequencias.count());

		// O erro fica gravado, não só na resposta.
		var erro = erros.findAllByImportacaoIdOrderByNumeroDaLinhaAsc(id).getFirst();
		assertEquals(3, erro.getNumeroDaLinha());
		assertEquals("turma em formato inesperado: \"texto solto\"", erro.getMensagem());
	}

	@Test
	void historicoERelatorioDaImportacao() throws Exception {
		var arquivo = planilha(CABECALHO, new Object[] { TURMA, 1d, "Ana", "90", 2d },
				new Object[] { TURMA, 2d, "Bruno", "200", 1d });
		var resposta = mvc.perform(importacao(xlsx(arquivo))).andReturn().getResponse().getContentAsString();
		String id = JsonPath.read(resposta, "$.id");

		mvc.perform(get("/api/importacoes"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id").value(id))
			.andExpect(jsonPath("$[0].linhasValidas").value(1))
			.andExpect(jsonPath("$[0].linhasComErro").value(1))
			// O histórico traz só os totais.
			.andExpect(jsonPath("$[0].erros").doesNotExist());

		mvc.perform(get("/api/importacoes/" + id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.erros", hasSize(1)))
			.andExpect(jsonPath("$.erros[0].linha").value(3))
			.andExpect(jsonPath("$.alunosNovos", hasSize(1)))
			.andExpect(jsonPath("$.alunosNovos[0].nome").value("Ana"));
	}

	@Test
	void relatorioDeImportacaoInexistenteDa404() throws Exception {
		mvc.perform(get("/api/importacoes/" + UUID.randomUUID()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Importação não encontrada."));
	}

	@Test
	void validaMatriculaPresencaEFaltas() throws Exception {
		var arquivo = planilha(CABECALHO, new Object[] { TURMA, "12A", "Matrícula com letra", "90", 1d },
				new Object[] { TURMA, 2d, "Presença acima de 100", "150", 1d },
				new Object[] { TURMA, 3d, "Presença negativa", "-1", 1d },
				new Object[] { TURMA, 4d, "Faltas quebradas", "90", "2,5" },
				new Object[] { TURMA, 5d, "Faltas negativas", "90", -1d },
				new Object[] { TURMA, 6d, "Aluno válido", "100", 0d });

		mvc.perform(importacao(xlsx(arquivo)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.linhasValidas").value(1))
			.andExpect(jsonPath("$.linhasComErro").value(5))
			.andExpect(jsonPath("$.erros[0].mensagem").value(startsWith("ID SIMADE deve ter só números")))
			.andExpect(jsonPath("$.erros[1].mensagem").value(startsWith("% de presença fora do intervalo")))
			.andExpect(jsonPath("$.erros[2].mensagem").value(startsWith("% de presença fora do intervalo")))
			.andExpect(jsonPath("$.erros[3].mensagem").value(startsWith("faltas deve ser um número inteiro")))
			.andExpect(jsonPath("$.erros[4].mensagem").value(startsWith("faltas deve ser um número inteiro")));

		assertEquals(1, alunos.count());
	}

	@Test
	void identificaAlunosNovosEAlunosSemResponsavel() throws Exception {
		var arquivo = planilha(CABECALHO, new Object[] { TURMA, 1d, "Ana", "90", 2d },
				new Object[] { TURMA, 2d, "Bruno", "80", 4d });

		mvc.perform(importacao(xlsx(arquivo)))
			.andExpect(jsonPath("$.alunosCriados").value(2))
			.andExpect(jsonPath("$.alunosNovos", hasSize(2)))
			.andExpect(jsonPath("$.alunosNovos[0].idTurma").value("2079040"))
			.andExpect(jsonPath("$.alunosSemResponsavel").value(2));

		responsaveis.save(new Responsavel(alunos.findById("1").orElseThrow(), "Maria", "Mãe", "34999990000", null));

		// Na segunda vez ninguém é novo, e só o Bruno continua sem responsável.
		mvc.perform(importacao(xlsx(arquivo)))
			.andExpect(jsonPath("$.alunosCriados").value(0))
			.andExpect(jsonPath("$.alunosAtualizados").value(2))
			.andExpect(jsonPath("$.alunosNovos", hasSize(0)))
			.andExpect(jsonPath("$.alunosSemResponsavel").value(1))
			.andExpect(jsonPath("$.semResponsavel[0].nome").value("Bruno"));
	}

	@Test
	void importa35000AlunosAcimaDoLimiteDeParametrosDoPostgres() throws Exception {
		// O PostgreSQL aceita até 32.767 parâmetros por consulta; sem a busca em lotes, esta importação falharia.
		int total = 35_000;
		var linhas = new Object[total + 1][];
		linhas[0] = CABECALHO;
		for (int i = 1; i <= total; i++) {
			linhas[i] = new Object[] { "1º EM REG 1 - " + (3000 + i % 200), 1_000_000d + i, "Aluno " + i, "85",
					(double) (i % 30) };
		}
		var arquivo = xlsx(planilha(linhas));

		long inicio = System.nanoTime();
		mvc.perform(importacao(arquivo))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.linhasValidas").value(total))
			.andExpect(jsonPath("$.alunosCriados").value(total))
			.andExpect(jsonPath("$.turmasCriadas").value(200));
		System.out.println("[desempenho] importar " + total + " alunos: " + (System.nanoTime() - inicio) / 1_000_000
				+ " ms");

		assertEquals(total, alunos.count());
		assertEquals(total, frequencias.count());
	}

	@Test
	void exigeOPeriodo() throws Exception {
		mvc.perform(multipart("/api/importacoes").file(xlsx(planilhaValida())))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Informe o período da frequência (data de início e de fim)."));
	}

	@Test
	void recusaPeriodoInvertidoNoFuturoOuMalFormatado() throws Exception {
		var arquivo = xlsx(planilhaValida());

		mvc.perform(multipart("/api/importacoes").file(arquivo).param("inicio", "2025-03-31").param("fim", "2025-03-01"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value(containsString("início do período deve ser anterior")));

		var amanha = LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(1).toString();
		mvc.perform(multipart("/api/importacoes").file(arquivo).param("inicio", INICIO).param("fim", amanha))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("O período não pode terminar no futuro."));

		mvc.perform(multipart("/api/importacoes").file(arquivo).param("inicio", "01/03/2025").param("fim", FIM))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value(containsString("formato AAAA-MM-DD")));

		assertEquals(0, alunos.count());
	}

	private static byte[] planilhaValida() throws IOException {
		return planilha(CABECALHO, new Object[] { TURMA, 1d, "Ana", "90", 2d });
	}

	private static MockMultipartFile xlsx(byte[] conteudo) {
		return new MockMultipartFile("arquivo", "frequencia.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", conteudo);
	}

	private static byte[] planilha(Object[]... linhas) throws IOException {
		try (var wb = new XSSFWorkbook(); var saida = new ByteArrayOutputStream()) {
			var aba = wb.createSheet();
			for (int i = 0; i < linhas.length; i++) {
				var row = aba.createRow(i);
				for (int j = 0; j < linhas[i].length; j++) {
					if (linhas[i][j] instanceof Double d) {
						row.createCell(j).setCellValue(d);
					}
					else {
						row.createCell(j).setCellValue(String.valueOf(linhas[i][j]));
					}
				}
			}
			wb.write(saida);
			return saida.toByteArray();
		}
	}

}
