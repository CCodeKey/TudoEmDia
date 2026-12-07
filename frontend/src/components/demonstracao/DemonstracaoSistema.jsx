import { useRef, useState } from 'react';
import { CircleCheck, FileText, LayoutDashboard, Plus, ReceiptText, RotateCcw, Search, Undo2, Wallet } from 'lucide-react';
import { AnelIndicador } from '../graficos/AnelIndicador';
import { BarrasCategoria } from '../graficos/BarrasCategoria';
import { Botao } from '../ui/Botao';
import { CampoSelecao, CampoTexto, CampoValor } from '../ui/Campos';
import { Vazio } from '../ui/Estados';
import { Selo, SeloDocumento, SeloObrigacao } from '../ui/Selo';
import { formatarData, formatarMoeda, plural, primeiroEUltimoDia } from '../../utils/formato';
import { FAIXA_INDICADOR } from '../../utils/rotulos';
import {
  CATEGORIAS_DEMO,
  DOCUMENTOS_DEMO,
  HOJE_DEMO,
  MES_DEMO,
  OBRIGACOES_DEMO,
  diasAtraso,
  resumir,
  situacaoDocumento,
  situacaoObrigacao,
} from './dadosDemo';

const TELAS = [
  { id: 'painel', rotulo: 'Painel', icone: LayoutDashboard },
  { id: 'obrigacoes', rotulo: 'Obrigações', icone: ReceiptText },
  { id: 'pagamentos', rotulo: 'Pagamentos', icone: Wallet },
  { id: 'documentos', rotulo: 'Documentos', icone: FileText },
];

const FILTROS = [
  { valor: '', rotulo: 'Todas' },
  { valor: 'PENDENTE', rotulo: 'Pendentes' },
  { valor: 'VENCIDA', rotulo: 'Vencidas' },
  { valor: 'PAGA', rotulo: 'Pagas' },
];

function BotaoPagar({ item, aoPagar }) {
  return (
    <Botao pequeno icone={CircleCheck} onClick={() => aoPagar(item)} aria-label={`Pagar ${item.descricao}`}>
      Pagar
    </Botao>
  );
}

function BotaoDesfazer({ item, aoDesfazer }) {
  return (
    <Botao
      variante="fantasma"
      pequeno
      icone={Undo2}
      onClick={() => aoDesfazer(item)}
      aria-label={`Desfazer pagamento de ${item.descricao}`}
    >
      Desfazer
    </Botao>
  );
}

function Indicador({ titulo, valor, detalhe, aoClicar }) {
  return (
    <button type="button" className="cartao demo__indicador" onClick={aoClicar}>
      <span>{titulo}</span>
      <strong className="numero">{valor}</strong>
      <small>{detalhe}</small>
    </button>
  );
}

function TelaPainel({ obrigacoes, aoPagar, aoFiltrar }) {
  const resumo = resumir(obrigacoes);
  const faixa = resumo.faixa && FAIXA_INDICADOR[resumo.faixa];

  return (
    <>
      <div className="demo__indicadores">
        <Indicador titulo="A pagar no mês" valor={formatarMoeda(resumo.aPagar)} detalhe="Pendentes e vencidas" aoClicar={() => aoFiltrar('')} />
        <Indicador titulo="Já pago no mês" valor={formatarMoeda(resumo.pago)} detalhe="Ver as pagas" aoClicar={() => aoFiltrar('PAGA')} />
        <Indicador
          titulo="Vencidas"
          valor={formatarMoeda(resumo.totalVencido)}
          detalhe={resumo.vencidas.length ? `${resumo.vencidas.length} em atraso` : 'Nenhuma em atraso'}
          aoClicar={() => aoFiltrar('VENCIDA')}
        />
        <div className="cartao demo__indicador demo__indicador--anel">
          <AnelIndicador percentual={resumo.percentual} cor={faixa?.cor} />
          <div>
            <span>Em dia</span>
            {faixa && <Selo tom={faixa.tom}>{faixa.rotulo}</Selo>}
            <small>
              {resumo.pagasEmDia} de {resumo.consideradas} no prazo
            </small>
          </div>
        </div>
      </div>

      <div className="demo__grade">
        <div className="cartao demo__cartao">
          <h4>Por categoria</h4>
          <BarrasCategoria itens={resumo.porCategoria} />
        </div>
        <div className="cartao demo__cartao">
          <h4>Vencidas e não pagas</h4>
          {resumo.vencidas.length ? (
            <ul className="demo__lista">
              {resumo.vencidas.map((item) => (
                <li key={item.id}>
                  <span>
                    <strong>{item.descricao}</strong>
                    <small>
                      {formatarMoeda(item.valor)} · {plural(diasAtraso(item), 'dia', 'dias')} de atraso
                    </small>
                  </span>
                  <BotaoPagar item={item} aoPagar={aoPagar} />
                </li>
              ))}
            </ul>
          ) : (
            <Vazio icone={CircleCheck} titulo="Nenhum atraso" descricao="Nenhuma obrigação vencida e não paga." />
          )}
        </div>
      </div>
    </>
  );
}

function FormularioDemo({ aoSalvar, aoCancelar }) {
  const { inicio, fim } = primeiroEUltimoDia(MES_DEMO);

  const enviar = (evento) => {
    evento.preventDefault();
    const campos = new FormData(evento.currentTarget);
    aoSalvar({
      descricao: campos.get('descricao').trim() || 'Nova obrigação',
      valor: Number(campos.get('valor')),
      vencimento: campos.get('vencimento'),
      categoria: campos.get('categoria'),
    });
  };

  return (
    <form className="cartao demo__formulario" onSubmit={enviar} aria-label="Nova obrigação de exemplo">
      <CampoTexto rotulo="Descrição" name="descricao" pequeno required maxLength={60} defaultValue="Conta de água" autoFocus />
      <CampoValor rotulo="Valor (R$)" name="valor" pequeno required max="999999" defaultValue="132.40" />
      <CampoTexto rotulo="Vencimento" name="vencimento" type="date" pequeno required min={inicio} max={fim} defaultValue={`${MES_DEMO}-26`} />
      <CampoSelecao rotulo="Categoria" name="categoria" pequeno defaultValue={CATEGORIAS_DEMO[1]}>
        {CATEGORIAS_DEMO.map((categoria) => (
          <option key={categoria}>{categoria}</option>
        ))}
      </CampoSelecao>
      <div className="linha">
        <Botao type="submit" variante="primario" pequeno>
          Salvar
        </Botao>
        <Botao variante="fantasma" pequeno onClick={aoCancelar}>
          Cancelar
        </Botao>
      </div>
    </form>
  );
}

function TelaObrigacoes({ obrigacoes, filtro, aoFiltrar, aoPagar, aoDesfazer }) {
  const [busca, setBusca] = useState('');
  const termo = busca.trim().toLocaleLowerCase('pt-BR');
  const visiveis = obrigacoes
    .filter((item) => !filtro || situacaoObrigacao(item) === filtro)
    .filter((item) => `${item.descricao} ${item.categoria}`.toLocaleLowerCase('pt-BR').includes(termo))
    .sort((a, b) => a.vencimento.localeCompare(b.vencimento));

  return (
    <div className="cartao tabela-envoltorio">
      <div className="demo__filtros">
        <div className="demo__busca">
          <Search size={16} aria-hidden />
          <input
            className="entrada entrada--pequena"
            type="search"
            placeholder="Buscar obrigação"
            aria-label="Buscar obrigação"
            value={busca}
            onChange={(evento) => setBusca(evento.target.value)}
          />
        </div>
        <div className="demo__chips" role="group" aria-label="Filtrar por situação">
          {FILTROS.map(({ valor, rotulo }) => (
            <button key={rotulo} type="button" aria-pressed={filtro === valor} onClick={() => aoFiltrar(valor)}>
              {rotulo}
            </button>
          ))}
        </div>
      </div>
      {visiveis.length ? (
        <table className="tabela">
          <thead>
            <tr>
              <th>Descrição</th>
              <th>Vencimento</th>
              <th>Situação</th>
              <th className="alinhar-direita">Valor</th>
              <th>
                <span className="visualmente-oculto">Ação</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {visiveis.map((item) => (
              <tr key={item.id}>
                <td className="tabela__principal" data-rotulo="">
                  {item.descricao}
                  <small>{item.categoria}</small>
                </td>
                <td data-rotulo="Vencimento">{formatarData(item.vencimento)}</td>
                <td data-rotulo="Situação">
                  <SeloObrigacao situacao={situacaoObrigacao(item)} pagaComAtraso={item.pagoEm > item.vencimento} />
                </td>
                <td className="alinhar-direita numero" data-rotulo="Valor">
                  {formatarMoeda(item.valor)}
                </td>
                <td className="demo__acao" data-rotulo="">
                  {item.pagoEm ? (
                    <BotaoDesfazer item={item} aoDesfazer={aoDesfazer} />
                  ) : (
                    <BotaoPagar item={item} aoPagar={aoPagar} />
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <Vazio icone={ReceiptText} titulo="Nenhuma obrigação encontrada" descricao="Ajuste a busca ou o filtro." />
      )}
    </div>
  );
}

function TelaPagamentos({ obrigacoes, aoDesfazer }) {
  const pagas = obrigacoes.filter((item) => item.pagoEm).sort((a, b) => b.pagoEm.localeCompare(a.pagoEm));
  return (
    <div className="cartao demo__cartao">
      {pagas.length ? (
        <ul className="demo__lista">
          {pagas.map((item) => (
            <li key={item.id}>
              <span>
                <strong>{item.descricao}</strong>
                <small>
                  {formatarMoeda(item.valor)} · pago em {formatarData(item.pagoEm)}
                </small>
              </span>
              <BotaoDesfazer item={item} aoDesfazer={aoDesfazer} />
            </li>
          ))}
        </ul>
      ) : (
        <Vazio icone={Wallet} titulo="Nenhum pagamento" descricao="Os pagamentos registrados aparecem aqui." />
      )}
    </div>
  );
}

function TelaDocumentos({ documentos, aoArquivar }) {
  return (
    <div className="cartao demo__cartao">
      <ul className="demo__lista">
        {documentos.map((item) => {
          const acao = item.arquivado ? 'Restaurar' : 'Arquivar';
          return (
            <li key={item.id}>
              <span>
                <strong>{item.nome}</strong>
                <small>Validade: {formatarData(item.validade)}</small>
              </span>
              <SeloDocumento situacao={situacaoDocumento(item)} />
              <Botao variante="fantasma" pequeno onClick={() => aoArquivar(item)} aria-label={`${acao} ${item.nome}`}>
                {acao}
              </Botao>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

// Prévia interativa do sistema na landing page: dados fictícios, só em memória, sem chamar a API
export function DemonstracaoSistema() {
  const [tela, setTela] = useState('painel');
  const [filtro, setFiltro] = useState('');
  const [obrigacoes, setObrigacoes] = useState(OBRIGACOES_DEMO);
  const [documentos, setDocumentos] = useState(DOCUMENTOS_DEMO);
  const [criando, setCriando] = useState(false);
  const [mensagem, setMensagem] = useState('');
  const abas = useRef({});
  const proximoId = useRef(OBRIGACOES_DEMO.length + 1);

  const abrir = (id) => {
    setTela(id);
    setCriando(false);
    setMensagem('');
  };

  const filtrar = (valor) => {
    abrir('obrigacoes');
    setFiltro(valor);
  };

  const definirPagamento = (alvo, pagoEm) => {
    setObrigacoes((itens) => itens.map((item) => (item.id === alvo.id ? { ...item, pagoEm } : item)));
    setMensagem(pagoEm ? `Pagamento de “${alvo.descricao}” registrado.` : `Pagamento de “${alvo.descricao}” desfeito.`);
  };
  const pagar = (item) => definirPagamento(item, HOJE_DEMO);
  const desfazer = (item) => definirPagamento(item, null);

  const salvar = (nova) => {
    const id = proximoId.current++;
    setObrigacoes((itens) => [...itens, { ...nova, id, pagoEm: null }]);
    filtrar('');
    setMensagem(`“${nova.descricao}” cadastrada.`);
  };

  const arquivar = (alvo) =>
    setDocumentos((itens) => itens.map((item) => (item.id === alvo.id ? { ...item, arquivado: !item.arquivado } : item)));

  const reiniciar = () => {
    setObrigacoes(OBRIGACOES_DEMO);
    setDocumentos(DOCUMENTOS_DEMO);
    setFiltro('');
    abrir('painel');
    setMensagem('Demonstração reiniciada.');
  };

  // Padrão de abas: as setas percorrem as telas, Home e End vão às pontas
  const navegarPorTeclado = (evento) => {
    const atual = TELAS.findIndex((item) => item.id === tela);
    const ultimo = TELAS.length - 1;
    const proxima = atual === ultimo ? 0 : atual + 1;
    const anterior = atual === 0 ? ultimo : atual - 1;
    const destino = {
      ArrowRight: proxima,
      ArrowDown: proxima,
      ArrowLeft: anterior,
      ArrowUp: anterior,
      Home: 0,
      End: ultimo,
    }[evento.key];
    if (destino === undefined) return;
    evento.preventDefault();
    abrir(TELAS[destino].id);
    abas.current[TELAS[destino].id]?.focus();
  };

  return (
    <div className="demo">
      <div className="demo__janela">
        <div className="demo__topo">
          <span className="demo__empresa">
            <span className="avatar" aria-hidden>
              PA
            </span>
            <span>
              <strong>Padaria Aurora</strong>
              <small>Dados fictícios · dia {formatarData(HOJE_DEMO)}</small>
            </span>
          </span>
          <Botao variante="fantasma" pequeno icone={RotateCcw} onClick={reiniciar}>
            Reiniciar
          </Botao>
        </div>

        <div className="demo__corpo">
          <div className="demo__menu" role="tablist" aria-label="Telas da demonstração" onKeyDown={navegarPorTeclado}>
            {TELAS.map(({ id, rotulo, icone: Icone }) => (
              <button
                key={id}
                ref={(elemento) => {
                  abas.current[id] = elemento;
                }}
                type="button"
                role="tab"
                id={`demo-aba-${id}`}
                aria-selected={tela === id}
                aria-controls="demo-tela"
                tabIndex={tela === id ? 0 : -1}
                onClick={() => abrir(id)}
              >
                <Icone size={18} aria-hidden />
                {rotulo}
              </button>
            ))}
          </div>

          <div className="demo__tela" role="tabpanel" id="demo-tela" aria-labelledby={`demo-aba-${tela}`} tabIndex={0}>
            <div className="demo__cabecalho">
              <h3>{TELAS.find((item) => item.id === tela).rotulo}</h3>
              {(tela === 'painel' || tela === 'obrigacoes') && (
                <Botao variante="primario" pequeno icone={Plus} aria-expanded={criando} onClick={() => setCriando(!criando)}>
                  Nova obrigação
                </Botao>
              )}
            </div>
            <p className="demo__mensagem" role="status">
              {mensagem}
            </p>
            {criando && <FormularioDemo aoSalvar={salvar} aoCancelar={() => setCriando(false)} />}
            {tela === 'painel' && <TelaPainel obrigacoes={obrigacoes} aoPagar={pagar} aoFiltrar={filtrar} />}
            {tela === 'obrigacoes' && (
              <TelaObrigacoes obrigacoes={obrigacoes} filtro={filtro} aoFiltrar={setFiltro} aoPagar={pagar} aoDesfazer={desfazer} />
            )}
            {tela === 'pagamentos' && <TelaPagamentos obrigacoes={obrigacoes} aoDesfazer={desfazer} />}
            {tela === 'documentos' && <TelaDocumentos documentos={documentos} aoArquivar={arquivar} />}
          </div>
        </div>
      </div>
    </div>
  );
}
