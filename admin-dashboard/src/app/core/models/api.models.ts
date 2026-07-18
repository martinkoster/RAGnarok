export interface DocumentEntity {
  id: string;
  filename: string;
  fileSize: number;
  mimeType: string | null;
  chunkCount: number;
  status: string;
  uploadTimestamp: string;
  summary: string | null;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface DocumentStats {
  totalDocuments: number;
}

export interface ServiceHealth {
  name: string;
  url: string;
  status: 'UP' | 'DOWN' | 'UNKNOWN';
  details?: string;
}

export interface QueryRequest {
  question: string;
}

export interface DocumentChunk {
  id: string;
  documentId: string;
  content: string;
  index: number;
  documentName: string;
}

export interface QueryResponse {
  answer: string;
  question: string;
  relevantChunks: DocumentChunk[];
}
