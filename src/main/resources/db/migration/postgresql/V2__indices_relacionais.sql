CREATE INDEX idx_prof_servico_servico ON profissional_servico(servico_id);
CREATE INDEX idx_disp_prof_dia ON disponibilidade(profissional_id, dia);
