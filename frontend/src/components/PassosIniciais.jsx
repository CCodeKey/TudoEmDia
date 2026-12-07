import { useEffect, useState } from 'react';
import { BellRing, Building2, ChevronLeft, ChevronRight, CircleCheck, Paperclip, UserPlus } from 'lucide-react';

// Tempo de exibição de cada etapa antes de avançar sozinha
const DURACAO_MS = 6000;

const PASSOS = [
  {
    icone: UserPlus,
    titulo: 'Crie sua conta',
    texto: 'Cadastro rápido, só com nome, e-mail e senha.',
    Demo: DemoConta,
  },
  {
    icone: Building2,
    titulo: 'Cadastre a empresa',
    texto: 'Informe o CNPJ e você passa a ser o proprietário.',
    Demo: DemoEmpresa,
  },
  {
    icone: BellRing,
    titulo: 'Lance as obrigações',
    texto: 'Anexe boletos e guias, e deixe os alertas trabalharem por você.',
    Demo: DemoObrigacoes,
  },
];

// Campo de formulário fictício: o valor "digita" sozinho, na ordem dada por `ordem`
function CampoDemo({ rotulo, valor, ordem }) {
  return (
    <div className="passos-demo__campo" style={{ '--ordem': ordem }}>
      <span>{rotulo}</span>
      <div className="passos-demo__entrada">
        <span className="passos-demo__digitado">{valor}</span>
      </div>
    </div>
  );
}

function DemoConta() {
  return (
    <>
      <p className="passos-demo__titulo">Criar conta</p>
      <CampoDemo rotulo="Nome" valor="Ana Souza" ordem={0} />
      <CampoDemo rotulo="E-mail" valor="ana@padaria.com.br" ordem={1} />
      <CampoDemo rotulo="Senha" valor="••••••••••" ordem={2} />
      <span className="passos-demo__botao" style={{ '--ordem': 3 }}>
        Criar conta
      </span>
    </>
  );
}

function DemoEmpresa() {
  return (
    <>
      <p className="passos-demo__titulo">Sua empresa</p>
      <CampoDemo rotulo="CNPJ" valor="12.345.678/0001-90" ordem={0} />
      <CampoDemo rotulo="Nome da empresa" valor="Padaria Pão Quente" ordem={1} />
      <span className="passos-demo__selo" style={{ '--ordem': 2 }}>
        <CircleCheck size={14} aria-hidden /> Você é o proprietário
      </span>
    </>
  );
}

function DemoObrigacoes() {
  const itens = [
    { nome: 'Aluguel', valor: 'R$ 2.400,00', situacao: 'Vence em 3 dias', tom: 'aviso' },
    { nome: 'DAS MEI', valor: 'R$ 75,90', situacao: 'Pendente', tom: 'info' },
    { nome: 'Energia', valor: 'R$ 512,30', situacao: 'Paga', tom: 'sucesso' },
  ];

  return (
    <>
      <p className="passos-demo__titulo">Obrigações</p>
      {itens.map(({ nome, valor, situacao, tom }, indice) => (
        <div key={nome} className="passos-demo__linha" style={{ '--ordem': indice }}>
          <Paperclip size={14} aria-hidden />
          <strong>{nome}</strong>
          <span>{valor}</span>
          <span className={`passos-demo__situacao passos-demo__situacao--${tom}`}>{situacao}</span>
        </div>
      ))}
      <span className="passos-demo__alerta" style={{ '--ordem': 3 }}>
        <BellRing size={14} aria-hidden /> Alerta enviado para a equipe
      </span>
    </>
  );
}

// Seção "Comece em poucos minutos": uma etapa por vez, com avanço automático e navegação manual
export function PassosIniciais() {
  const [atual, setAtual] = useState(0);
  const [pausado, setPausado] = useState(false);
  const [movimentoReduzido] = useState(
    () => typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  );
  const automatico = !pausado && !movimentoReduzido;

  useEffect(() => {
    if (!automatico) return undefined;
    const temporizador = setTimeout(() => setAtual((i) => (i + 1) % PASSOS.length), DURACAO_MS);
    return () => clearTimeout(temporizador);
  }, [atual, automatico]);

  const irPara = (indice) => setAtual((indice + PASSOS.length) % PASSOS.length);
  const { titulo, texto, Demo } = PASSOS[atual];

  return (
    <div
      className="passos"
      style={{ '--duracao': `${DURACAO_MS}ms` }}
      onMouseEnter={() => setPausado(true)}
      onMouseLeave={() => setPausado(false)}
      onFocus={() => setPausado(true)}
      onBlur={() => setPausado(false)}
    >
      <ol className="passos__trilha">
        {PASSOS.map((passo, indice) => {
          const estado = indice < atual ? 'feito' : indice === atual ? 'atual' : 'futuro';
          return (
            <li key={passo.titulo} className={`passos__item passos__item--${estado}`}>
              <button
                type="button"
                onClick={() => irPara(indice)}
                aria-current={indice === atual ? 'step' : undefined}
                aria-label={`Etapa ${indice + 1}: ${passo.titulo}`}
              >
                <span className="passos__bolinha">{indice + 1}</span>
                <span className="passos__rotulo">{passo.titulo}</span>
              </button>
              {indice < PASSOS.length - 1 && (
                <span className="passos__conector" aria-hidden>
                  <span
                    key={atual}
                    className={`passos__preenchimento${indice === atual && automatico ? ' passos__preenchimento--correndo' : ''}`}
                  />
                </span>
              )}
            </li>
          );
        })}
      </ol>

      <div className="passos__navegacao">
        <button
          type="button"
          className="passos__seta passos__seta--anterior"
          onClick={() => irPara(atual - 1)}
          aria-label="Etapa anterior"
        >
          <ChevronLeft size={22} aria-hidden />
        </button>

        <div className="passos__palco" aria-live="polite">
          <span className="passos__contador">
            Etapa {atual + 1} de {PASSOS.length}
          </span>
          <div key={atual} className="passos__conteudo">
            <div className="passos__texto">
              <h3>{titulo}</h3>
              <p>{texto}</p>
            </div>
            <div className="passos-demo" aria-hidden>
              <div className="passos-demo__barra">
                <span />
                <span />
                <span />
              </div>
              <div className="passos-demo__corpo">
                <Demo />
              </div>
            </div>
          </div>
        </div>

        <button
          type="button"
          className="passos__seta passos__seta--proxima"
          onClick={() => irPara(atual + 1)}
          aria-label="Próxima etapa"
        >
          <ChevronRight size={22} aria-hidden />
        </button>
      </div>
    </div>
  );
}
