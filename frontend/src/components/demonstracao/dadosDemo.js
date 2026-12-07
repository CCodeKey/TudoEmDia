import { mesAtual, somarMeses } from '../../utils/formato';

// A demonstração roda sempre no dia 18 do mês corrente: há contas pagas, vencidas e a vencer
// em qualquer dia em que a página for aberta
export const MES_DEMO = mesAtual();
export const HOJE_DEMO = `${MES_DEMO}-18`;

const dia = (numero) => `${MES_DEMO}-${String(numero).padStart(2, '0')}`;

export const CATEGORIAS_DEMO = ['Folha de pagamento', 'Aluguel e consumo', 'Impostos', 'Fornecedores'];

export const OBRIGACOES_DEMO = [
  { id: 1, descricao: 'Aluguel da loja', categoria: 'Aluguel e consumo', valor: 3200, vencimento: dia(10), pagoEm: dia(9) },
  { id: 2, descricao: 'Folha de pagamento', categoria: 'Folha de pagamento', valor: 7850, vencimento: dia(5), pagoEm: dia(5) },
  { id: 3, descricao: 'Internet e telefone', categoria: 'Aluguel e consumo', valor: 189.9, vencimento: dia(12), pagoEm: dia(11) },
  { id: 4, descricao: 'Conta de luz', categoria: 'Aluguel e consumo', valor: 487.9, vencimento: dia(15), pagoEm: null },
  { id: 5, descricao: 'Contador', categoria: 'Fornecedores', valor: 650, vencimento: dia(18), pagoEm: dia(17) },
  { id: 6, descricao: 'DAS Simples Nacional', categoria: 'Impostos', valor: 812.45, vencimento: dia(20), pagoEm: null },
  { id: 7, descricao: 'Distribuidora Central', categoria: 'Fornecedores', valor: 1940, vencimento: dia(25), pagoEm: null },
];

// Validades em meses a partir do mês da demonstração
const validade = (meses) => `${somarMeses(MES_DEMO, meses)}-10`;

export const DOCUMENTOS_DEMO = [
  { id: 1, nome: 'Alvará de funcionamento', validade: validade(5), arquivado: false },
  { id: 2, nome: 'Contrato de aluguel', validade: validade(14), arquivado: false },
  { id: 3, nome: 'Certidão negativa de débitos', validade: validade(0), arquivado: false },
];

export function situacaoDocumento({ arquivado, validade: data }) {
  if (arquivado) return 'ARQUIVADO';
  return data < HOJE_DEMO ? 'VENCIDO' : 'ATIVO';
}

export function situacaoObrigacao({ pagoEm, vencimento }) {
  if (pagoEm) return 'PAGA';
  return vencimento < HOJE_DEMO ? 'VENCIDA' : 'PENDENTE';
}

export function diasAtraso({ vencimento }) {
  return Number(HOJE_DEMO.slice(8)) - Number(vencimento.slice(8));
}

// Mesmas contas do painel real (RN84 a RN90)
export function resumir(obrigacoes) {
  const somar = (itens) => itens.reduce((soma, item) => soma + item.valor, 0);
  const vencidas = obrigacoes
    .filter((item) => situacaoObrigacao(item) === 'VENCIDA')
    .sort((a, b) => a.vencimento.localeCompare(b.vencimento));
  const consideradas = obrigacoes.filter((item) => item.vencimento <= HOJE_DEMO);
  const pagasEmDia = consideradas.filter((item) => item.pagoEm && item.pagoEm <= item.vencimento).length;
  const percentual = consideradas.length ? (pagasEmDia * 100) / consideradas.length : null;
  let faixa = null;
  if (percentual != null) faixa = percentual >= 90 ? 'VERDE' : percentual >= 70 ? 'AMARELO' : 'VERMELHO';

  return {
    aPagar: somar(obrigacoes.filter((item) => !item.pagoEm)),
    pago: somar(obrigacoes.filter((item) => item.pagoEm)),
    vencidas,
    totalVencido: somar(vencidas),
    consideradas: consideradas.length,
    pagasEmDia,
    percentual,
    faixa,
    porCategoria: CATEGORIAS_DEMO.map((categoria) => ({
      categoria,
      total: somar(obrigacoes.filter((item) => item.categoria === categoria)),
    })).filter((item) => item.total > 0),
  };
}
