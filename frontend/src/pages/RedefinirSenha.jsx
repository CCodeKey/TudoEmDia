import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { MailX } from 'lucide-react';
import { Botao } from '../components/ui/Botao';
import { CampoSenha } from '../components/ui/Campos';
import { Carregando } from '../components/ui/Carregando';
import { Aviso, Vazio } from '../components/ui/Estados';
import { ForcaSenha } from '../components/ui/ForcaSenha';
import { useCarregar } from '../hooks/useCarregar';
import { authService } from '../services/authService';
import { validarSenha } from '../utils/senha';

// O token chega no fragmento do link (#token=...), que o navegador não envia ao servidor nem no Referer
function lerToken(hash) {
  return new URLSearchParams(hash.replace(/^#/, '')).get('token') ?? '';
}

// Página aberta pelo link do e-mail de redefinição (RN98, RN99)
export function RedefinirSenha() {
  const local = useLocation();
  const navegar = useNavigate();
  const [token] = useState(() => lerToken(local.hash));
  const [senha, setSenha] = useState('');
  const [confirmacao, setConfirmacao] = useState('');
  const [erros, setErros] = useState({});
  const [erroGeral, setErroGeral] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const [linkInvalido, setLinkInvalido] = useState(!token);
  const { carregando, erro: erroValidacao } = useCarregar(
    () => (token ? authService.validarRecuperacao(token) : Promise.resolve(null)),
    [token],
  );

  useEffect(() => {
    document.title = 'Nova senha · TudoEmDia';
  }, []);

  // Tira o token da barra de endereço e do histórico assim que ele é lido
  useEffect(() => {
    if (local.hash) navegar(local.pathname, { replace: true });
  }, [local.hash, local.pathname, navegar]);

  if (carregando && token) return <Carregando />;
  if (linkInvalido || erroValidacao) {
    return (
      <Vazio
        icone={MailX}
        titulo="Link inválido ou expirado"
        descricao="O link de redefinição vale por 30 minutos e só pode ser usado uma vez. Peça um novo para continuar."
        acao={<Link to="/recuperar-senha">Pedir um novo link</Link>}
      />
    );
  }

  async function enviar(evento) {
    evento.preventDefault();
    const locais = {};
    const erroSenha = validarSenha(senha);
    if (erroSenha) locais.senha = erroSenha;
    else if (senha !== confirmacao) locais.confirmacao = 'As senhas não são iguais.';
    setErros(locais);
    setErroGeral(null);
    if (Object.keys(locais).length) return;

    setEnviando(true);
    try {
      await authService.redefinirSenha(token, senha);
      navegar('/login', { replace: true, state: { aviso: 'Senha alterada. Entre com a nova senha.' } });
    } catch (falha) {
      setEnviando(false);
      if (falha.status === 422) {
        setLinkInvalido(true);
        return;
      }
      setErros(falha.campos ?? {});
      setErroGeral(falha.message);
    }
  }

  return (
    <>
      <h2>Criar nova senha</h2>
      <p>Escolha uma senha que você ainda não usa no TudoEmDia.</p>
      <form className="formulario" onSubmit={enviar} noValidate>
        {erroGeral && <Aviso tom="perigo">{erroGeral}</Aviso>}
        <div className="pilha pilha--p">
          <CampoSenha
            rotulo="Nova senha"
            autoComplete="new-password"
            value={senha}
            onChange={(evento) => {
              setSenha(evento.target.value);
              setErros({});
            }}
            erro={erros.senha}
            ajuda={senha ? undefined : 'Pelo menos 8 caracteres, com letras e números.'}
          />
          <ForcaSenha senha={senha} />
        </div>
        <CampoSenha
          rotulo="Confirme a nova senha"
          autoComplete="new-password"
          value={confirmacao}
          onChange={(evento) => {
            setConfirmacao(evento.target.value);
            setErros({});
          }}
          erro={erros.confirmacao}
        />
        <Botao type="submit" variante="primario" bloco carregando={enviando}>
          Salvar nova senha
        </Botao>
      </form>
    </>
  );
}
