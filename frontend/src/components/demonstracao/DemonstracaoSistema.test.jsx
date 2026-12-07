import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DemonstracaoSistema } from './DemonstracaoSistema';

const linha = (nome) => screen.getByText(nome).closest('tr');

describe('demonstração do sistema', () => {
  it('pagar no painel zera as vencidas, e reiniciar traz a conta de volta', async () => {
    const usuario = userEvent.setup();
    render(<DemonstracaoSistema />);
    await usuario.click(screen.getByRole('button', { name: 'Pagar Conta de luz' }));
    expect(screen.getByText('Nenhum atraso')).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Reiniciar' }));
    expect(screen.getByRole('button', { name: 'Pagar Conta de luz' })).toBeInTheDocument();
  });

  it('filtra, busca, paga e desfaz na tela de obrigações', async () => {
    const usuario = userEvent.setup();
    render(<DemonstracaoSistema />);
    await usuario.click(screen.getByRole('tab', { name: 'Obrigações' }));
    await usuario.click(screen.getByRole('button', { name: 'Vencidas' }));
    expect(screen.queryByText('Aluguel da loja')).not.toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Todas' }));
    await usuario.type(screen.getByRole('searchbox'), 'das simples');
    await usuario.click(screen.getByRole('button', { name: 'Pagar DAS Simples Nacional' }));
    expect(within(linha('DAS Simples Nacional')).getByText('Paga')).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: /Desfazer pagamento de DAS/ }));
    expect(within(linha('DAS Simples Nacional')).getByText('Pendente')).toBeInTheDocument();
  });

  it('cadastra uma obrigação e a mostra na lista', async () => {
    const usuario = userEvent.setup();
    render(<DemonstracaoSistema />);
    await usuario.click(screen.getByRole('button', { name: 'Nova obrigação' }));
    await usuario.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(linha('Conta de água')).toHaveTextContent('132,40');
  });

  it('troca de tela com as setas do teclado', async () => {
    const usuario = userEvent.setup();
    render(<DemonstracaoSistema />);
    await usuario.click(screen.getByRole('tab', { name: 'Painel' }));
    await usuario.keyboard('{ArrowRight}');
    expect(screen.getByRole('tab', { name: 'Obrigações' })).toHaveFocus();
    expect(screen.getByRole('tabpanel', { name: 'Obrigações' })).toBeInTheDocument();
  });
});
