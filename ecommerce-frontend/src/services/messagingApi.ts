import { api } from './api';

export const messagingApi = {
  // Créer une conversation
  createConversation: async (subject: string, firstMessage: string, orderId?: string) => {
    const { data } = await api.post('/conversations', { subject, firstMessage, orderId });
    return data.data;
  },

  // Liste des conversations
  getConversations: async (page = 0, size = 20) => {
    const { data } = await api.get('/conversations', { params: { page, size } });
    return data.data;
  },

  // Historique des messages (paginé)
  getMessages: async (conversationId: string, page = 0, size = 30) => {
    const { data } = await api.get(`/conversations/${conversationId}/messages`, {
      params: { page, size, sort: 'createdAt,desc' },
    });
    return data.data;
  },

  // Marquer comme lus (fallback REST)
  markAsRead: async (conversationId: string) => {
    await api.patch(`/conversations/${conversationId}/read`);
  },

  // Assigner un agent (caissier)
  assignAgent: async (conversationId: string, agentId: string) => {
    const { data } = await api.patch(`/conversations/${conversationId}/assign`, null, {
      params: { agentId },
    });
    return data.data;
  },

  // Fermer une conversation
  closeConversation: async (conversationId: string) => {
    await api.patch(`/conversations/${conversationId}/close`);
  },

  // Upload fichier/image vers Cloudinary via le backend
  uploadFile: async (file: File): Promise<{ url: string; fileName: string }> => {
    const form = new FormData();
    form.append('file', file);
    const { data } = await api.post('/files/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data.data;
  },
};
