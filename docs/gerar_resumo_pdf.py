"""Gera o resumo funcional do sistema em output/pdf, sem alterar o código Java."""
from pathlib import Path
import sys
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "build" / "pdf-deps"))

from reportlab.pdfgen import canvas
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import Paragraph, Spacer, Table, TableStyle, Frame, Flowable

FONT_DIR = Path("C:/Windows/Fonts")
pdfmetrics.registerFont(TTFont("Guia", str(FONT_DIR / "arial.ttf")))
pdfmetrics.registerFont(TTFont("GuiaBold", str(FONT_DIR / "arialbd.ttf")))
pdfmetrics.registerFontFamily("Guia", normal="Guia", bold="GuiaBold")

NAVY = colors.HexColor("#18324D")
TEAL = colors.HexColor("#087F8C")
TEXT = colors.HexColor("#24364A")
MUTED = colors.HexColor("#56677A")
LIGHT = colors.HexColor("#EDF6F8")
LINE = colors.HexColor("#D9E3EB")
PAGE_W, PAGE_H = A4
MARGIN = 43
WIDTH = PAGE_W - MARGIN * 2

BODY = ParagraphStyle("body", fontName="Guia", fontSize=10.5, leading=14.6,
                      textColor=TEXT, spaceAfter=7)
SMALL = ParagraphStyle("small", parent=BODY, fontSize=9, leading=12.2, spaceAfter=4)
CELL = ParagraphStyle("cell", parent=BODY, fontSize=9.2, leading=12.2, spaceAfter=0)
HEAD_CELL = ParagraphStyle("headcell", parent=CELL, fontName="GuiaBold", textColor=colors.white)
H2 = ParagraphStyle("heading", parent=BODY, fontName="GuiaBold", fontSize=13,
                    leading=17, textColor=NAVY, spaceBefore=9, spaceAfter=7)
CALLOUT = ParagraphStyle("callout", parent=BODY, fontSize=11, leading=15.5, spaceAfter=0)


def p(text, small=False):
    return Paragraph(text, SMALL if small else BODY)


def h(text):
    return Paragraph(text, H2)


def table(headers, rows, widths, font_style=CELL):
    data = [[Paragraph(escape(x), HEAD_CELL) for x in headers]]
    data += [[Paragraph(x, font_style) for x in row] for row in rows]
    result = Table(data, colWidths=widths, hAlign="LEFT")
    result.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), NAVY),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, colors.HexColor("#F3F6F9")]),
        ("LEFTPADDING", (0, 0), (-1, -1), 9),
        ("RIGHTPADDING", (0, 0), (-1, -1), 9),
        ("TOPPADDING", (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
        ("LINEBELOW", (0, 0), (-1, 0), 0.5, NAVY),
        ("LINEBELOW", (0, 1), (-1, -1), 0.35, LINE),
    ]))
    return result


def box(text):
    result = Table([[Paragraph(text, CALLOUT)]], colWidths=[WIDTH])
    result.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, -1), LIGHT),
        ("BOX", (0, 0), (-1, -1), 0.6, LINE),
        ("LEFTPADDING", (0, 0), (-1, -1), 13),
        ("RIGHTPADDING", (0, 0), (-1, -1), 13),
        ("TOPPADDING", (0, 0), (-1, -1), 12),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 12),
    ]))
    return result


class Fluxo(Flowable):
    def __init__(self):
        Flowable.__init__(self)
        self.width, self.height = WIDTH, 72

    def draw(self):
        c = self.canv
        gap = 13
        w = (WIDTH - gap * 4) / 5
        labels = [("1. Cotar", "Ver rota e preço"), ("2. Solicitar", "Reservar veículo"),
                  ("3. Pagar", "Confirmar pedido"), ("4. Despachar", "Iniciar transporte"),
                  ("5. Entregar", "Liberar veículo")]
        for i, (title, sub) in enumerate(labels):
            x = i * (w + gap)
            c.setFillColor(LIGHT)
            c.setStrokeColor(LINE)
            c.roundRect(x, 10, w, 54, 6, fill=1, stroke=1)
            c.setFillColor(NAVY)
            c.setFont("GuiaBold", 9.3)
            c.drawCentredString(x + w / 2, 44, title)
            c.setFont("Guia", 7.5)
            c.setFillColor(MUTED)
            c.drawCentredString(x + w / 2, 27, sub)
            if i < 4:
                x1 = x + w + 2
                c.setStrokeColor(TEAL)
                c.line(x1, 37, x1 + 9, 37)
                c.line(x1 + 6, 40, x1 + 9, 37)
                c.line(x1 + 6, 34, x1 + 9, 37)


PAGES = [
    ("Visão geral do sistema", "Uma transportadora simulada, operada pelo terminal.", [
        box("<b>O Java Route Planner organiza a contratação e o acompanhamento de fretes.</b> "
            "O cliente informa origem, destino e peso; o sistema encontra a menor rota, calcula o preço "
            "e acompanha o pedido até a entrega ou o cancelamento."),
        h("Quem usa o sistema"),
        table(["Perfil", "O que faz"], [
            ["<b>Cliente</b>", "Simula preços, solicita fretes e consulta seus dados e pedidos. "
             "Paga e cancela seus pedidos e consulta um relatório pessoal dos fretes."],
            ["<b>Gerente de logística</b>", "Cadastra veículos, cidades e estradas; consulta a frota e todos os pedidos. "
             "Despacha cargas, confirma entregas e gera o relatório operacional."],
        ], [115, WIDTH - 115]),
        h("Como uma entrega acontece"),
        Fluxo(),
        p("A <b>cotação</b> apenas consulta a rota e o preço. A <b>solicitação</b> cria o pedido e "
          "reserva o veículo imediatamente, antes do pagamento."),
        h("Exemplo: 10 kg de Natal para Parnamirim"),
        p("<b>1.</b> O cliente entra no sistema e simula a cotação. A rota tem 15 km na malha inicial do RN."),
        p("<b>2.</b> Escolhe a moto <b>ABC1D23</b>, com capacidade de 40 kg. O preço é "
          "<b>R$ 30,25</b>: taxa de R$ 10,00 mais R$ 1,35 por km."),
        p("<b>3.</b> Ao solicitar o frete, o pedido recebe um ID e fica aguardando pagamento. "
          "A moto deixa de aparecer entre os veículos livres para novos fretes."),
        p("<b>4.</b> O cliente registra o pagamento. O gerente despacha a carga e, ao final, confirma a entrega."),
        p("<b>5.</b> O pedido fica no histórico e a moto volta a estar disponível."),
        h("O que a aplicação representa"),
        p("<b>Frota:</b> conjunto de veículos. <b>Malha rodoviária:</b> cidades e estradas cadastradas. "
          "<b>Frete:</b> serviço de transporte contratado."),
        p("O uso é pelo terminal. Pagamento e entrega são registros simulados: não há cobrança bancária "
          "nem rastreamento real de veículos.", small=True),
    ]),
    ("Acesso de cliente e gerente", "O cliente contrata fretes; o gerente administra e opera as entregas.", [
        table(["Ação", "Cliente", "Gerente"], [
            ["Login / trocar usuário", "Sim", "Sim"],
            ["Cadastrar cliente", "Sim", "Sim"],
            ["Consultar seus dados", "Sim", "Sim"],
            ["Consultar pedidos", "Somente os próprios", "Todos"],
            ["Simular cotação de frete", "Sim", "Sim"],
            ["Solicitar frete", "Sim", "Não"],
            ["Pagar pedido", "Somente os próprios", "Não"],
            ["Cancelar pedido antes do despacho", "Somente os próprios", "Não"],
            ["Cadastrar, consultar e atualizar/remover veículos", "Não", "Sim"],
            ["Cadastrar cidades e estradas", "Não", "Sim"],
            ["Despachar carga paga", "Não", "Sim"],
            ["Confirmar entrega", "Não", "Sim"],
            ["Gerar relatório pessoal", "Sim", "Não"],
            ["Gerar relatório operacional", "Não", "Sim"],
        ], [239, 135, WIDTH - 374]),
        Spacer(1, 12),
        box("<b>Sem login:</b> é possível entrar, cadastrar um cliente ou sair. "
            "O cadastro público cria apenas clientes; o gerente inicial é cadastrado na primeira execução."),
        h("Como o acesso é protegido"),
        p("<b>No menu:</b> aparecem somente as ações permitidas para o perfil conectado. "
          "Um cliente não vê as opções de cadastrar veículos, gerenciar a malha ou despachar cargas."),
        p("<b>Antes do formulário:</b> digitar manualmente o número de uma opção oculta também é "
          "bloqueado. O sistema recusa a ação antes de pedir placa, modelo ou outros dados."),
        p("<b>Na operação:</b> as regras de negócio conferem novamente o perfil e, quando necessário, "
          "o dono do pedido. Um cliente não pode pagar ou cancelar pedidos de outra pessoa."),
    ]),
    ("Funcionalidades principais", "15 operações no total; o menu varia conforme o perfil conectado.", [
        table(["Opção", "Como funciona"], [
            ["<b>1. Login / trocar usuário</b>", "Verifica login e senha e aplica as permissões do perfil."],
            ["<b>2. Cadastrar veículo</b>", "Gerente informa tipo, placa, modelo, capacidade e atributos específicos."],
            ["<b>3. Consultar frota</b>", "Gerente vê os veículos, suas capacidades e se estão livres ou alocados."],
            ["<b>4. Remover / atualizar veículo</b>", "Gerente altera o modelo de veículo livre ou remove um sem histórico."],
            ["<b>5. Cadastrar cidade</b>", "Gerente adiciona uma cidade à malha, mesmo sem estradas ainda."],
            ["<b>6. Cadastrar estrada</b>", "Gerente liga duas cidades existentes com uma distância positiva."],
            ["<b>7. Cadastrar cliente</b>", "Cadastro público com nome, login, senha, CPF/CNPJ e cidade base."],
            ["<b>8. Meus dados / pedidos</b>", "Cliente vê seus pedidos; gerente pode consultar todos os pedidos."],
            ["<b>9. Simular cotação</b>", "Busca a menor rota e calcula tarifas para os veículos disponíveis."],
            ["<b>10. Solicitar frete</b>", "Cliente escolhe um veículo; o sistema cria o pedido e faz a reserva."],
            ["<b>11. Pagar pedido</b>", "Cliente proprietário muda o pedido de aguardando pagamento para pago."],
            ["<b>12. Despachar carga</b>", "Gerente coloca um pedido pago em trânsito."],
            ["<b>13. Confirmar entrega</b>", "Gerente conclui um pedido em trânsito e libera o veículo."],
            ["<b>14. Cancelar pedido</b>", "Cliente proprietário cancela antes do trânsito e libera o veículo."],
            ["<b>15. Relatório por perfil</b>", "Cliente vê seus fretes e valores; gerente vê faturamento e frota globais."],
        ], [190, WIDTH - 190]),
        h("Como a rota e o preço são calculados"),
        p("As cidades são pontos de um <b>grafo</b>; as estradas são ligações com distâncias. "
          "Cada estrada pode ser percorrida nos dois sentidos. O algoritmo <b>Dijkstra</b> "
          "soma as distâncias e encontra o caminho de menor quilometragem entre origem e destino."),
        p("Exemplo: uma ligação direta de 100 km perde para um caminho de 30 km + 40 km, "
          "pois o segundo totaliza 70 km. Sem cidades válidas ou conexão, o sistema recusa a contratação."),
        p("Depois, cada tipo de veículo aplica sua própria tarifa. A carga precisa caber na capacidade "
          "do veículo e a distância deve respeitar seu limite. Os valores usam <b>BigDecimal</b>, "
          "com arredondamento para duas casas decimais.", small=True),
    ]),
    ("Regras, dados e relatórios", "Validações que mantêm o fluxo de entrega consistente.", [
        h("Estados do pedido"),
        table(["Estado atual", "Próximas ações permitidas"], [
            ["<b>AGUARDANDO_PAGAMENTO</b>", "Cliente proprietário paga ou cancela."],
            ["<b>PAGO</b>", "Gerente despacha; cliente proprietário ainda pode cancelar."],
            ["<b>EM_TRANSITO</b>", "Gerente confirma a entrega. Cancelamento bloqueado."],
            ["<b>ENTREGUE / CANCELADO</b>", "Estados finais: o veículo fica livre e o pedido não pode ser reaberto."],
        ], [200, WIDTH - 200]),
        p("<b>Sem pular etapas:</b> um pedido não pode ser entregue antes de ser pago e despachado. "
          "Um veículo atende apenas um pedido ativo por vez. Não é permitido excluir veículo citado no histórico.", small=True),
        h("Tipos de veículo e restrições"),
        table(["Tipo", "Capacidade cadastrável", "Distância máxima"], [
            ["Motocicleta", "Maior que zero até 150 kg", "120 km"],
            ["Carro", "Acima de 150 até 450 kg", "350 km"],
            ["Furgão", "Acima de 450 até 1.500 kg", "700 km"],
            ["Caminhão", "Acima de 1.500 kg", "Sem limite específico por tipo"],
        ], [90, 225, WIDTH - 315]),
        p("Cada veículo tem sua capacidade exata, que pode ser menor que o teto do tipo. "
          "A tarifa considera distância e características do veículo; peso e cidades do caminho também "
          "entram nas fórmulas de alguns tipos. Há limites mínimos de cilindradas, porta-malas, volume e eixos.", small=True),
        h("O que fica salvo"),
        p("O arquivo <b>data/sistema/sistema.txt</b> guarda malha, usuários, tipos e disponibilidade dos veículos, "
          "pedidos e seus estados. O histórico preserva a rota e o valor contratados. "
          "Cada alteração confirmada é salva; ao reabrir, os dados e as reservas são recuperados."),
        p("A gravação usa um arquivo temporário e substituição atômica. Um bloqueio impede duas instâncias "
          "de usar a mesma pasta de dados. Senhas ficam como hash com salt; Base64 nos campos "
          "preserva a formatação, mas não criptografa os dados cadastrais.", small=True),
        h("O que o relatório mostra"),
        p("<b>Cliente:</b> valores a pagar, fretes pagos e contagens apenas dos seus pedidos. "
          "<b>Gerente:</b> faturamento global e veículos em rota, alocados e disponíveis. "
          "Pendentes e cancelados não entram no faturamento. Ambos mostram pedidos por estado."),
        h("Como iniciar e quais são os limites"),
        p("No Windows, execute <b>.\\executar.ps1</b> na raiz do projeto, com JDK 21 ou superior. "
          "Na primeira execução, cadastre o gerente; quatro veículos de exemplo são criados. "
          "Cadastre um cliente na opção 7 e entre pela opção 1.", small=True),
        p("O sistema é local e acadêmico: não realiza pagamentos ou reembolsos reais, não usa GPS "
          "e não calcula impostos, pedágios ou várias entregas por viagem. CPF/CNPJ é obrigatório, "
          "mas seus dígitos verificadores não são validados.", small=True),
    ]),
    ("Relatórios e casos de uso", "O polimorfismo está nas regras de cálculo dos relatórios.", [
        h("Usuário concreto, papel em enum"),
        p("Todos os usuários são objetos de <b>Usuario</b>. O enum <b>PapelUsuario</b> contém "
          "CLIENTE ou GERENTE. Não existem mais as subclasses Cliente e GerenteLogistica. "
          "O papel determina o acesso; a senha e os dados existentes continuam válidos."),
        h("Mesma chamada, regras diferentes"),
        table(["Implementação", "O que calcula"], [
            ["<b>RelatorioCliente</b>", "Filtra pelo cliente conectado. Soma valores a pagar, pagos e cancelados; "
             "conta seus fretes ativos e entregas concluídas. Não mostra a frota ou valores de outras pessoas."],
            ["<b>RelatorioGerente</b>", "Considera todos os pedidos. Calcula faturamento e receita pendente; "
             "conta veículos em rota, alocados e disponíveis na frota."],
        ], [135, WIDTH - 135]),
        p("As duas classes herdam de <b>Relatorio</b> e implementam "
          "<b>calcularTotaisFinanceiros()</b> e <b>calcularIndicadoresOperacionais()</b>. "
          "A opção 15 usa o mesmo contrato e executa os cálculos da implementação escolhida. "
          "A diferença vai além do título exibido. O outro exemplo de polimorfismo está nas tarifas dos veículos.", small=True),
        h("Principais casos de uso"),
        table(["Ator / ação", "Fluxo e resultado"], [
            ["Ambos: autenticar", "Login e senha válidos iniciam a sessão e liberam o menu do papel."],
            ["Gerente: frota e malha", "Cadastra veículos, cidades e estradas; atualização e remoção respeitam reservas e histórico."],
            ["Ambos: cotar", "Origem, destino e peso produzem a menor rota e preços dos veículos que atendem."],
            ["Cliente: contratar e pagar", "Solicita o frete, reserva o veículo e paga antes do despacho."],
            ["Gerente: operar entrega", "Despacha um pedido pago; confirma a entrega em trânsito e libera o veículo."],
            ["Cliente: cancelar", "Cancela apenas seu pedido, antes do trânsito; o veículo fica livre."],
            ["Ambos: relatório", "Cliente recebe valores pessoais; gerente recebe indicadores globais da operação."],
        ], [150, WIDTH - 150]),
        p("Cada relatório possui ID e data/hora. Os valores dos pedidos são copiados ao gerar, "
          "preservando uma fotografia daquele momento. Para ver alterações posteriores, gere novamente.", small=True),
    ]),
    ("Cinco estudos de risco", "Situação, problema, impacto e mitigação ligados ao código.", [
        p("<b>Contexto atual:</b> há uma sessão por terminal, uma ação por vez e bloqueio de outra "
          "instância na mesma base. Os cenários de muitos usuários tratam de uma futura versão multiusuário.", small=True),
        table(["Situação", "Problema e impacto", "Mitigação / classes"], [
            ["<b>1. Disputa pela última moto</b>",
             "Dois pedidos leem o mesmo veículo como disponível. Podem prometer dois fretes sem capacidade, atrasando a entrega.",
             "<b>Implementado:</b> reserva sincronizada em Veiculo e SistemaFretes; a segunda tentativa falha. "
             "GerenciadorArquivos valida reservas e bloqueia outra instância."],
            ["<b>2. Muitos relatórios ao mesmo tempo</b>",
             "Sobre 100 mil pedidos, consultas repetidas de clientes e gerente multiplicariam cópias e cálculos, "
             "consumindo CPU e memória e aumentando a espera.",
             "<b>Atual:</b> Relatorio captura valores imutáveis e a CLI executa em sequência. "
             "<b>Proposto:</b> cache por usuário e versão dos dados, fila limitada e prazo máximo de espera."],
            ["<b>3. Cliente tenta relatório global</b>",
             "Se o acesso fosse filtrado só na tela, poderia obter pedidos e valores de outras pessoas, expondo dados privados.",
             "<b>Implementado:</b> SistemaFretes usa a sessão; RelatorioCliente filtra o ID; "
             "RelatorioGerente recusa papel cliente. PedidoFrete valida o dono nas alterações."],
            ["<b>4. Falha ao salvar pagamento ou entrega</b>",
             "Gravar pedido e frota em momentos diferentes poderia perder estado ou criar veículo ocupado sem pedido correspondente.",
             "<b>Implementado:</b> GerenciadorArquivos usa snapshot único, temporário e troca atômica, "
             "com validação na leitura. Backup externo ainda é necessário contra falha de disco."],
            ["<b>5. Muitas buscas em malha grande</b>",
             "Dijkstra refaz mapas e a fila a cada busca. Muitas consultas numa malha grande consomem recursos, "
             "atrasando a cotação e o próximo comando.",
             "<b>Atual:</b> Main chama PlanejadorRotas de forma síncrona. <b>Proposto:</b> cache por cidades e versão "
             "da MalhaRodoviaria; fila limitada de cálculos com timeout e aviso de lotação."],
        ], [105, 185, WIDTH - 290]),
        h("Enfileirar resolve a lentidão?"),
        p("Uma fila síncrona faz a solicitação aguardar sua vez e o resultado. Ela limita a concorrência, "
          "mas não acelera cada cálculo. Sem limite de tamanho e espera, a fila também pode crescer demais. "
          "Cache, filas e timeout são propostas; ainda não estão implementados.", small=True),
    ]),
]


def generate():
    output = ROOT / "output" / "pdf" / "resumo-sistema-route-planner.pdf"
    output.parent.mkdir(parents=True, exist_ok=True)
    c = canvas.Canvas(str(output), pagesize=A4, pageCompression=1)
    c.setTitle("Java Route Planner - Resumo do sistema")
    c.setAuthor("Documentação do projeto Java Route Planner")
    c.setSubject("Funcionalidades e funcionamento da gestão de fretes")
    for index, (title, subtitle, content) in enumerate(PAGES, 1):
        c.setFillColor(TEAL)
        c.rect(MARGIN, PAGE_H - 45, 28, 4, fill=1, stroke=0)
        c.setFont("GuiaBold", 8)
        c.drawString(MARGIN + 38, PAGE_H - 45, "JAVA ROUTE PLANNER  /  RESUMO FUNCIONAL")
        c.setFillColor(NAVY)
        c.setFont("GuiaBold", 23)
        c.drawString(MARGIN, PAGE_H - 84, title)
        c.setFont("Guia", 10)
        c.setFillColor(MUTED)
        c.drawString(MARGIN, PAGE_H - 104, subtitle)
        flowables = list(content)
        frame = Frame(MARGIN, 61, WIDTH, PAGE_H - 184, leftPadding=0, rightPadding=0,
                      topPadding=0, bottomPadding=0)
        frame.addFromList(flowables, c)
        if flowables:
            raise RuntimeError(f"Conteúdo excedeu a página {index}: {len(flowables)} blocos restantes")
        c.setStrokeColor(LINE)
        c.line(MARGIN, 47, PAGE_W - MARGIN, 47)
        c.setFont("Guia", 8)
        c.setFillColor(MUTED)
        c.drawString(MARGIN, 32, "Base: README e código Java do projeto.")
        c.drawRightString(PAGE_W - MARGIN, 32, f"{index} / {len(PAGES)}")
        c.showPage()
    c.save()
    print(output)


if __name__ == "__main__":
    generate()
