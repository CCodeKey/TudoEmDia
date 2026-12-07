import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router';
import { MailCheck } from 'lucide-react';
import { Botao } from '../components/ui/Botao';
import { CampoTexto } from '../components/ui/Campos';
import { Aviso, Vazio } from '../components/ui/Estados';
import { authService } from '../services/authService';

// Pedido do link de redefinição de senha (RN97)
export function RecuperarSenha() {
  const local = useLocation();
  const [email, setEmail] = useState(local.state?.email ?? '');
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const [enviado, setEnviado] = useState(false);

  useEffect(() => {
    document.title = 'Recuperar senha · TudoEmDia';
  }, []);

  async function enviar(evento) {
    evento.preventDefault();
    setErro(null);
    setEnviando(true);
    try {
      await authService.solicitarRecuperacao(email);
      setEnviado(true);
    } catch (falha) {
      setErro(falha.campos?.email ?? falha.message);
    } finally {
      setEnviando(false);
    }
  }

  // A mesma mensagem com ou sem conta: a tela não revela quais e-mails estão cadastrados
  if (enviado) {
    return (
      <Vazio
        icone={MailCheck}
        titulo="Confira seu e-mail"
        descricao={`Se houver uma conta com ${email.trim()}, enviamos um link para criar uma nova senha. Ele vale por 30 minutos e só pode ser usado uma vez. Confira também a caixa de spam.`}
        acao={<Link to="/login">Voltar para o login</Link>}
      />
    );
  }

  return (
    <>
      <h2>Recuperar senha</h2>
      <p>Informe o e-mail da sua conta. Enviaremos um link para você criar uma nova senha.</p>
      <form className="formulario" onSubmit={enviar}>
        {erro && <Aviso tom="perigo">{erro}</Aviso>}
        <CampoTexto
          rotulo="E-mail"
          type="email"
          autoComplete="email"
          value={email}
          onChange={(evento) => setEmail(evento.target.value)}
          required
        />
        <Botao type="submit" variante="primario" bloco carregando={enviando}>
          Enviar link
        </Botao>
      </form>
      <p className="layout-auth__alternativa">
        Lembrou a senha? <Link to="/login">Entrar</Link>
      </p>
    </>
  );
}
