import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';
import {
  ArrowDown,
  ArrowRight,
  BellRing,
  Calculator,
  CalendarCheck,
  ChevronDown,
  CircleCheck,
  Clock,
  FileLock2,
  Mail,
  Repeat,
  UserCog,
  UsersRound,
  Wallet,
} from 'lucide-react';
import fundoChamada from '../assets/cta-card.png';
import { DemonstracaoSistema } from '../components/demonstracao/DemonstracaoSistema';
import { IconeGithub, IconeLinkedin } from '../components/IconesMarcas';
import { Marca } from '../components/Marca';
import { PassosIniciais } from '../components/PassosIniciais';
import { RodapeLanding } from '../components/RodapeLanding';
import { iniciais } from '../utils/formato';

// Selos decorativos ao redor do título
const SELOS_HEROI = [
  { icone: Clock, texto: 'Vence em 3 dias', tom: 'aviso' },
  { icone: CircleCheck, texto: 'Aluguel pago!', tom: 'sucesso' },
  { icone: BellRing, texto: 'Alerta enviado', tom: 'info' },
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
    destaque: true,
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

// Pessoas fictícias da prévia da tela de equipe
const MEMBROS_EXEMPLO = [
  { nome: 'Ana', email: 'ana.souza@exemplo.com', perfil: 'Proprietário', voce: true },
  { nome: 'João', email: 'joao.silva@exemplo.com', perfil: 'Financeiro' },
  { nome: 'Mariana', email: 'mariana.ferreira@exemplo.com', perfil: 'Contador' },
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

// Revela os elementos uma única vez, quando o contêiner entra na tela. Sem suporte a
// IntersectionObserver ou com movimento reduzido, o conteúdo já nasce visível
function useRevelarAoEntrar() {
  const [animar] = useState(
    () =>
      typeof window !== 'undefined' &&
      'IntersectionObserver' in window &&
      !window.matchMedia('(prefers-reduced-motion: reduce)').matches
  );
  const [revelado, setRevelado] = useState(!animar);
  const ref = useRef(null);

  useEffect(() => {
    if (revelado || !ref.current) return undefined;
    const observador = new IntersectionObserver(
      ([entrada]) => {
        if (entrada.isIntersecting) {
          setRevelado(true);
          observador.disconnect();
        }
      },
      { threshold: 0.15, rootMargin: '0px 0px -8% 0px' }
    );
    observador.observe(ref.current);
    return () => observador.disconnect();
  }, [revelado]);

  return { ref, animar, revelado };
}

function CartaoDesenvolvedor({ nome, foto, github, linkedin }) {
  const [semFoto, setSemFoto] = useState(!foto);
  const usuarioGithub = github?.split('/').filter(Boolean).pop();

  return (
    <li className="landing__dev">
      {semFoto ? (
        <span className="landing__dev-foto landing__dev-foto--iniciais" aria-hidden>
          {iniciais(nome)}
        </span>
      ) : (
        <img className="landing__dev-foto" src={foto} alt={`Foto de ${nome}`} loading="lazy" onError={() => setSemFoto(true)} />
      )}
      <div className="landing__dev-dados">
        <h3>{nome}</h3>
        <p>{usuarioGithub ? `@${usuarioGithub}` : ''}</p>
      </div>
      {(github || linkedin) && (
        <div className="landing__dev-links">
          {github && (
            <a href={github} target="_blank" rel="noreferrer" aria-label={`GitHub de ${nome}`} title="GitHub">
              <IconeGithub size={16} />
            </a>
          )}
          {linkedin && (
            <a href={linkedin} target="_blank" rel="noreferrer" aria-label={`LinkedIn de ${nome}`} title="LinkedIn">
              <IconeLinkedin size={16} />
            </a>
          )}
        </div>
      )}
    </li>
  );
}

// Página inicial para quem ainda não entrou no sistema
export function Landing() {
  const recursos = useRevelarAoEntrar();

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
            <a href="#quem-faz">Equipe</a>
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

            <br/>
            <br/>

            <section id="demonstracao" aria-labelledby="titulo-demonstracao">
              <h2 id="titulo-demonstracao" className="visualmente-oculto">
                Demonstração interativa
              </h2>
              <DemonstracaoSistema />
            </section>
          </div>
        </section>

        <section className="landing__secao landing__secao--clara" aria-labelledby="recursos">
          <div className="landing__largura">
            <div className="landing__cabecalho-secao">
              <h2 id="recursos">Papel, planilha, e-mail, memória…</h2>
              <p>Quando as obrigações estão espalhadas, é fácil perder um prazo, pagar multa e juros, ou não saber quem
              pagou o quê.</p>
              <br />
              <p className="p-recursos">O TudoEmDia reúne tudo e avisa antes que vire problema</p>
            </div>
            <div
              ref={recursos.ref}
              className={[
                'landing__recursos',
                recursos.animar && 'landing__recursos--animado',
                recursos.revelado && 'landing__recursos--revelado',
              ]
                .filter(Boolean)
                .join(' ')}
            >
              {RECURSOS.map(({ icone: Icone, titulo, texto, destaque }, indice) => (
                <article
                  key={titulo}
                  className={`cartao landing__recurso${destaque ? ' landing__recurso--largo' : ''}`}
                  style={{ '--ordem': indice }}
                >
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
            <PassosIniciais />
          </div>
        </section>

        <section className="landing__secao landing__secao--equipe" aria-labelledby="equipe">
          <div className="landing__largura">
            <div className="landing__cabecalho-secao">
              <h2 id="equipe">Cada pessoa com o acesso certo</h2>
              <p>
                Convide por e-mail. Cada perfil vê e faz só o que precisa, e o histórico registra quem fez cada
                alteração.
              </p>
            </div>
            <div className="landing__acessos">
              {/* Prévia ilustrativa da tela de equipe */}
              <div className="cartao landing__equipe-previa" aria-hidden>
                <div className="landing__equipe-abas">
                  <span className="landing__equipe-aba landing__equipe-aba--ativa">
                    <UsersRound size={15} /> Pessoas
                  </span>
                  <span className="landing__equipe-aba">
                    <Mail size={15} /> Convites
                  </span>
                </div>
                <div className="landing__equipe-cabecalho">
                  <span>Pessoa</span>
                  <span>Perfil</span>
                </div>
                <ul className="landing__equipe-lista">
                  {MEMBROS_EXEMPLO.map(({ nome, email, perfil, voce }) => (
                    <li key={email} className="landing__equipe-linha">
                      <span className="landing__equipe-avatar">{nome[0]}</span>
                      <span className="landing__equipe-pessoa">
                        <strong>
                          {nome}
                          {voce && <span> (você)</span>}
                        </strong>
                        <small>{email}</small>
                      </span>
                      <span className="landing__equipe-perfil">
                        {perfil}
                        <ChevronDown size={14} />
                      </span>
                    </li>
                  ))}
                </ul>
              </div>

              <ul className="landing__perfis">
                {PERFIS.map(({ icone: Icone, nome, texto }) => (
                  <li key={nome} className="landing__perfil">
                    <div>
                      <h3>{nome}</h3>
                      <p>{texto}</p>
                    </div>
                    <span className="landing__icone">
                      <Icone size={20} aria-hidden />
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </section>

        <section className="landing__secao landing__secao--ponte">
          <div className="landing__largura">
            <div
              className="landing__chamada"
              style={{ '--chamada-fundo': `url(${fundoChamada})` }}
            >
              <div className="landing__chamada-conteudo">
                <h2>Deixe os prazos com a gente</h2>
                <p>Crie sua conta e cadastre a primeira obrigação hoje.</p>
                <Link to="/cadastro" className="botao landing__botao-contorno">
                  Começar agora
                  <ArrowRight size={18} aria-hidden />
                </Link>
              </div>
            </div>
          </div>
        </section>

        <section className="landing__secao landing__secao--quem-faz" aria-labelledby="quem-faz">
          <div className="landing__largura landing__quem-faz">
            <div className="landing__quem-faz-texto">
              <h2 id="quem-faz">Quem faz o TudoEmDia</h2>
              <p>
                O projeto foi idealizado e desenvolvido por esta equipe, do levantamento de requisitos à entrega do
                sistema.
              </p>
            </div>
            <ul className="landing__devs" aria-label="Integrantes da equipe">
              {DESENVOLVEDORES.map((desenvolvedor) => (
                <CartaoDesenvolvedor key={desenvolvedor.nome} {...desenvolvedor} />
              ))}
            </ul>
          </div>
        </section>
      </main>

      <RodapeLanding />
    </div>
  );
}
