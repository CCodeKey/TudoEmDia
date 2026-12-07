import { api } from './api';

export const authService = {
  prepararCsrf: () => api.get('/auth/csrf'),
  usuarioLogado: () => api.get('/auth/me', { ignorar401: true }),
  entrar: (email, senha) => api.post('/auth/login', { email, senha }, { ignorar401: true }),
  cadastrar: (dados) => api.post('/auth/cadastro', dados),
  sair: () => api.post('/auth/logout', undefined, { ignorar401: true }),
  // Recuperação de senha (RN97 a RN99): o token vai sempre no corpo, nunca na URL da API
  solicitarRecuperacao: (email) => api.post('/auth/recuperacao-senha', { email }),
  validarRecuperacao: (token) => api.post('/auth/recuperacao-senha/validacao', { token }),
  redefinirSenha: (token, senha) => api.post('/auth/recuperacao-senha/redefinicao', { token, senha }),
};

export const contaService = {
  meusDados: () => api.get('/conta/dados'),
  excluir: (senha) => api.post('/conta/exclusao', { senha }),
  desconectarDispositivo: (id) => api.delete(`/conta/dispositivos/${id}`),
};
