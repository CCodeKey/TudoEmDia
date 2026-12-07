import { Link } from 'react-router';
import { Marca } from './Marca';

const COLUNAS = [
  {
    titulo: 'Produto',
    links: [
      { texto: 'Demonstração', ancora: '#demonstracao' },
      { texto: 'Recursos', ancora: '#recursos' },
      { texto: 'Como funciona', ancora: '#como-funciona' },
      { texto: 'Quem faz', ancora: '#quem-faz' },
    ],
  },
  {
    titulo: 'Acesso',
    links: [
      { texto: 'Entrar', rota: '/login' },
      { texto: 'Criar conta', rota: '/cadastro' },
    ],
  },
  {
    // Política de privacidade acessível em todas as páginas (RNF14)
    titulo: 'Institucional',
    links: [
      { texto: 'Política de privacidade', rota: '/privacidade' },
      { texto: 'Termos de uso', rota: '/termos' },
    ],
  },
];

// Rodapé completo da landing page; as demais páginas usam o <Rodape /> compacto
export function RodapeLanding() {
  const ano = new Date().getFullYear();

  return (
    <footer className="rodape-landing">
      <div className="landing__largura">
        <div className="rodape-landing__grade">
          <div className="rodape-landing__marca">
            <Marca clara />
            <p>
              Gestão de obrigações, pagamentos e documentos para pequenas empresas e MEIs, com alertas antes de cada
              vencimento.
            </p>
          </div>

          {COLUNAS.map(({ titulo, links }) => (
            <nav key={titulo} className="rodape-landing__coluna" aria-label={titulo}>
              <h2>{titulo}</h2>
              <ul>
                {links.map(({ texto, ancora, rota }) => (
                  <li key={texto}>{rota ? <Link to={rota}>{texto}</Link> : <a href={ancora}>{texto}</a>}</li>
                ))}
              </ul>
            </nav>
          ))}
        </div>

        <div className="rodape-landing__base">
          <span>© {ano} TudoEmDia. Todos os direitos reservados.</span>
          <a href="#">Voltar ao topo ↑</a>
        </div>
      </div>
    </footer>
  );
}
