import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import {
  ArrowDown,
  ArrowRight,
  BellRing,
  Calculator,
  CalendarCheck,
  ChartColumn,
  CircleCheck,
  Clock,
  FileDown,
  FileLock2,
  Repeat,
  ShieldCheck,
  UserCog,
  UsersRound,
  Wallet,
} from 'lucide-react';
import { DemonstracaoSistema } from '../components/demonstracao/DemonstracaoSistema';
import { IconeGithub, IconeLinkedin } from '../components/IconesMarcas';
import { Marca } from '../components/Marca';
import { Rodape } from '../components/Rodape';
import { iniciais } from '../utils/formato';

// Selos decorativos ao redor do título
const SELOS_HEROI = [
  { icone: Clock, texto: 'Vence em 3 dias', tom: 'aviso' },
  { icone: CircleCheck, texto: 'Aluguel pago!', tom: 'sucesso' },
  { icone: BellRing, texto: 'Alerta enviado', tom: 'info' },
];

const BENEFICIOS = [
  { icone: CalendarCheck, titulo: 'Contas sob controle', texto: 'Boletos e impostos em um só lugar, sem planilhas.' },
  { icone: BellRing, titulo: 'Alertas por e-mail', texto: 'Aviso antes do prazo e no dia do vencimento.' },
  { icone: FileDown, titulo: 'Relatórios em PDF', texto: 'Tudo pronto para enviar ao contador.' },
];

// Funcionalidades do MVP (docs/01-escopo.md)
const RECURSOS = [
  {
    icone: CalendarCheck,
    titulo: 'Obrigações sob controle',
    texto: 'Boletos, impostos, aluguel e fornecedores com valor, categoria e vencimento. A situação muda sozinha: pendente, paga ou vencida.',
  },
  {
    icone: Repeat,
    titulo: 'Contas que se repetem',
    texto: 'Cadastre uma vez e o sistema cria as próximas ocorrências todo mês ou todo ano, inclusive nos meses sem dia 31.',
  },
  {
    icone: BellRing,
    titulo: 'Alertas antes do prazo',
    texto: 'E-mails 7, 3 e 1 dia antes e no dia do vencimento, para cada pessoa da equipe que precisa saber.',
  },
  {
    icone: Wallet,
    titulo: 'Histórico de pagamentos',
    texto: 'Registre quando e quanto foi pago, com juros ou multa, e saiba sempre quem registrou cada pagamento.',
  },
  {
    icone: FileLock2,
    titulo: 'Documentos com validade',
    texto: 'Alvarás, contratos e certidões guardados em um só lugar, com aviso de vencido. Sem link público.',
  },
  {
    icone: ChartColumn,
    titulo: 'Painel do mês',
    texto: 'Total a pagar, o que já foi pago, as contas em atraso e quanto cada categoria pesa no mês.',
  },
];

const PASSOS = [
  { titulo: 'Crie sua conta', texto: 'Cadastro rápido, só com nome, e-mail e senha.' },
  { titulo: 'Cadastre a empresa', texto: 'Informe o CNPJ e você passa a ser o proprietário.' },
  { titulo: 'Lance as obrigações', texto: 'Anexe boletos e guias, e deixe os alertas trabalharem por você.' },
];

const PERFIS = [
  {
    icone: UserCog,
    nome: 'Proprietário',
    texto: 'Acompanha tudo, cadastra documentos, convida a equipe e define quem recebe os alertas.',
  },
  {
    icone: Wallet,
    nome: 'Financeiro',
    texto: 'Cadastra obrigações, configura recorrências e registra os pagamentos do dia a dia.',
  },
  {
    icone: Calculator,
    nome: 'Contador',
    texto: 'Consulta obrigações, documentos e histórico, e exporta relatórios em PDF.',
  },
];

// Equipe do projeto. Campos vazios (null) são omitidos: sem foto, aparecem as iniciais;
// sem github ou linkedin, o botão correspondente não aparece
const DESENVOLVEDORES = [
  {
    nome: 'Gabriel Tertuliano',
    foto: 'https://avatars.githubusercontent.com/u/105808889?v=4',
    github: 'https://github.com/CCodekey',
    linkedin: null,
  },
  {
    nome: 'Hellen Lima',
    foto: 'https://avatars.githubusercontent.com/u/109177631?v=4',
    github: 'https://github.com/hellenilda',
    linkedin: null,
  },
  {
    nome: 'Marcos Ferreira',
    foto: null,
    github: null,
    linkedin: null,
  },
];

function CartaoDesenvolvedor({ nome, foto, github, linkedin }) {
  const [semFoto, setSemFoto] = useState(!foto);
  const usuarioGithub = github?.split('/').filter(Boolean).pop();

  return (
    <article className="cartao landing__dev">
      {semFoto ? (
        <span className="landing__dev-foto landing__dev-foto--iniciais" aria-hidden>
          {iniciais(nome)}
        </span>
      ) : (
        <img className="landing__dev-foto" src={foto} alt={`Foto de ${nome}`} loading="lazy" onError={() => setSemFoto(true)} />
      )}
      <h3>{nome}</h3>
      {usuarioGithub && <p className="texto-fraco">@{usuarioGithub}</p>}
      {(github || linkedin) && (
        <div className="landing__dev-links">
          {github && (
            <a href={github} target="_blank" rel="noreferrer" aria-label={`GitHub de ${nome}`} title="GitHub">
              <IconeGithub />
            </a>
          )}
          {linkedin && (
            <a href={linkedin} target="_blank" rel="noreferrer" aria-label={`LinkedIn de ${nome}`} title="LinkedIn">
              <IconeLinkedin />
            </a>
          )}
        </div>
      )}
    </article>
  );
}

// Página inicial para quem ainda não entrou no sistema
export function Landing() {
  useEffect(() => {
    document.title = 'TudoEmDia · Obrigações, pagamentos e documentos da sua empresa';
  }, []);

  return (
    <div className="landing">
      <header className="landing__topo">
        <div className="landing__topo-interno">
          <Marca />
          <nav className="landing__menu" aria-label="Seções da página">
            <a href="#demonstracao">Demonstração</a>
            <a href="#recursos">Recursos</a>
            <a href="#como-funciona">Como funciona</a>
            <a href="#equipe">Equipe</a>
          </nav>
          <nav className="landing__acesso" aria-label="Acesso">
            <Link to="/login" className="botao botao--fantasma">
              Entrar
            </Link>
            <Link to="/cadastro" className="botao botao--primario">
              Criar conta
            </Link>
          </nav>
        </div>
      </header>

      <main>
        <section className="landing__heroi">
          <div className="landing__largura">
            <div className="landing__heroi-texto">
              {SELOS_HEROI.map(({ icone: Icone, texto, tom }, indice) => (
                <span
                  key={texto}
                  className={`landing__flutuante landing__flutuante--${indice + 1} landing__flutuante--${tom}`}
                  aria-hidden
                >
                  <Icone size={16} />
                  {texto}
                </span>
              ))}
              <span className="landing__sobretitulo">Para pequenas empresas e MEIs</span>
              <h1>
                Nenhuma conta esquecida.
                <br />
                <span>Tudo em dia.</span>
              </h1>
              <p>
                Organize boletos, impostos e documentos da empresa em um só lugar, receba alertas antes de cada
                vencimento e divida o trabalho com sua equipe e seu contador.
              </p>
              <div className="linha landing__acoes">
                <a href="#demonstracao" className="botao botao--fantasma landing__botao-grande landing__botao-demo">
                  Testar a demonstração
                  <ArrowDown size={18} aria-hidden />
                </a>
                <Link to="/cadastro" className="botao botao--primario landing__botao-grande">
                  Começar agora
                  <ArrowRight size={18} aria-hidden />
                </Link>
              </div>
            </div>

            <ul className="landing__beneficios">
              {BENEFICIOS.map(({ icone: Icone, titulo, texto }) => (
                <li key={titulo}>
                  <span className="landing__icone">
                    <Icone size={20} aria-hidden />
                  </span>
                  <span>
                    <strong>{titulo}</strong>
                    {texto}
                  </span>
                </li>
              ))}
            </ul>

            <section id="demonstracao" aria-labelledby="titulo-demonstracao">
              <h2 id="titulo-demonstracao" className="visualmente-oculto">
                Demonstração interativa
              </h2>
              <DemonstracaoSistema />
            </section>
          </div>
        </section>

        <section className="landing__secao" aria-labelledby="problema">
          <div className="landing__largura landing__problema">
            <h2 id="problema">Papel, planilha, e-mail, memória…</h2>
            <p>
              Quando as obrigações estão espalhadas, é fácil perder um prazo, pagar multa e juros, ou não saber quem
              pagou o quê. O TudoEmDia reúne tudo e avisa antes que vire problema.
            </p>
          </div>
        </section>

        <section className="landing__secao landing__secao--clara" aria-labelledby="recursos">
          <div className="landing__largura">
            <div className="landing__cabecalho-secao">
              <h2 id="recursos">Tudo o que a rotina financeira precisa</h2>
              <p>Do lançamento da conta ao relatório para o contador.</p>
            </div>
            <div className="landing__recursos">
              {RECURSOS.map(({ icone: Icone, titulo, texto }) => (
                <article key={titulo} className="cartao landing__recurso">
                  <span className="landing__icone">
                    <Icone size={20} aria-hidden />
                  </span>
                  <h3>{titulo}</h3>
                  <p>{texto}</p>
                </article>
              ))}
            </div>
          </div>
        </section>

        <section className="landing__secao" aria-labelledby="como-funciona">
          <div className="landing__largura">
            <div className="landing__cabecalho-secao">
              <h2 id="como-funciona">Comece em poucos minutos</h2>
            </div>
            <ol className="landing__passos">
              {PASSOS.map((passo, indice) => (
                <li key={passo.titulo}>
                  <span className="landing__numero">{indice + 1}</span>
                  <h3>{passo.titulo}</h3>
                  <p>{passo.texto}</p>
                </li>
              ))}
            </ol>
          </div>
        </section>

        <section className="landing__secao landing__secao--clara" aria-labelledby="equipe">
          <div className="landing__largura">
            <div className="landing__cabecalho-secao">
              <h2 id="equipe">Cada pessoa com o acesso certo</h2>
              <p>
                Convide por e-mail. Cada perfil vê e faz só o que precisa, e o histórico registra quem fez cada
                alteração.
              </p>
            </div>
            <div className="landing__perfis">
              {PERFIS.map(({ icone: Icone, nome, texto }) => (
                <article key={nome} className="cartao landing__perfil">
                  <span className="landing__icone">
                    <Icone size={20} aria-hidden />
                  </span>
                  <div>
                    <h3>{nome}</h3>
                    <p>{texto}</p>
                  </div>
                </article>
              ))}
            </div>
            <ul className="landing__selos">
              <li>
                <ShieldCheck size={18} aria-hidden /> Dados isolados por empresa
              </li>
              <li>
                <UsersRound size={18} aria-hidden /> Acesso desativado sem perder o histórico
              </li>
              <li>
                <FileDown size={18} aria-hidden /> Exportação em PDF
              </li>
            </ul>
          </div>
        </section>

        <section className="landing__secao">
          <div className="landing__largura">
            <div className="landing__chamada">
              <div>
                <h2>Deixe os prazos com a gente</h2>
                <p>Crie sua conta e cadastre a primeira obrigação hoje.</p>
              </div>
              <Link to="/cadastro" className="botao landing__botao-grande landing__botao-claro">
                Criar minha conta
                <ArrowRight size={18} aria-hidden />
              </Link>
            </div>
          </div>
        </section>

        <section className="landing__secao landing__secao--clara" aria-labelledby="quem-faz">
          <div className="landing__largura">
            <div className="landing__cabecalho-secao">
              <h2 id="quem-faz">Quem faz o TudoEmDia</h2>
              <p>O projeto foi idealizado e desenvolvido por esta equipe.</p>
            </div>
            <div className="landing__devs">
              {DESENVOLVEDORES.map((desenvolvedor) => (
                <CartaoDesenvolvedor key={desenvolvedor.nome} {...desenvolvedor} />
              ))}
            </div>
          </div>
        </section>
      </main>

      <Rodape />
    </div>
  );
}
