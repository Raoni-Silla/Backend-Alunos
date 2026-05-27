package com.agrupa.tat_3ds.service;

import com.agrupa.tat_3ds.form.AdicionarNovoAlunoForm;
import com.agrupa.tat_3ds.form.MoverAlunoForm;
import com.agrupa.tat_3ds.models.Grupo;
import com.agrupa.tat_3ds.models.GrupoUsuario;
import com.agrupa.tat_3ds.models.Usuario;
import com.agrupa.tat_3ds.repository.GrupoRepository;
import com.agrupa.tat_3ds.repository.GrupoUsuarioRepository;
import com.agrupa.tat_3ds.repository.TrabalhoEmGrupoRepository;
import com.agrupa.tat_3ds.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GrupoUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;
    private final GrupoUsuarioRepository grupoUsuarioRepository;
    private final TrabalhoEmGrupoRepository trabalhoEmGrupoRepository;


    @Transactional
    public GrupoUsuario moverUsuario(Integer idUsuario, Integer idGrupo, Integer posicao) {

        Optional<Usuario> usuarioOpt = usuarioRepository.findById(idUsuario);
        Optional<Grupo> grupoOpt = grupoRepository.findById(idGrupo);

        if (usuarioOpt.isEmpty() || grupoOpt.isEmpty()) {
            return null;
        }

        Usuario usuario = usuarioOpt.get();
        Grupo grupoDestino = grupoOpt.get();

        List<GrupoUsuario> existentes = grupoUsuarioRepository.findByUsuario(usuario);

        List<GrupoUsuario> existentesNoMesmoGrupo = existentes.stream()
                .filter(g -> g.getGrupo() != null
                        && g.getGrupo().getTrabalhoEmGrupo() != null
                        && g.getGrupo().getTrabalhoEmGrupo().getIdTrabalho()
                        .equals(grupoDestino.getTrabalhoEmGrupo().getIdTrabalho()))
                .toList();

        Optional<GrupoUsuario> talvezMesmoPar =
                grupoUsuarioRepository.findByUsuarioAndGrupo(usuario, grupoDestino);

        if (talvezMesmoPar.isPresent()) {
            GrupoUsuario gp = talvezMesmoPar.get();
            gp.setPosicao(posicao);
            return grupoUsuarioRepository.save(gp);
        }

        for (GrupoUsuario antigo : existentesNoMesmoGrupo) {
            antigo.setUsuario(null);
            grupoUsuarioRepository.save(antigo);
        }

        Optional<GrupoUsuario> vaga = grupoUsuarioRepository.findByGrupo(grupoDestino)
                .stream()
                .filter(g -> g.getUsuario() == null)
                .findFirst();

        if (vaga.isEmpty()) return null;

        GrupoUsuario gu = vaga.get();
        gu.setUsuario(usuario);

        usuario.setIdGrupo(grupoDestino.getIdGrupo());
        usuarioRepository.save(usuario);

        return grupoUsuarioRepository.save(gu);
    }


    @Transactional
    public int resetPosicoesAll() {

        List<GrupoUsuario> todos = grupoUsuarioRepository.findAll();

        int count = 0;

        for (GrupoUsuario gu : todos) {
            if (gu.getUsuario() != null) {
                gu.setUsuario(null);
                count++;
            }
        }

        grupoUsuarioRepository.saveAll(todos);

        List<Usuario> usuarios = usuarioRepository.findAll();
        for (Usuario u : usuarios) {
            u.setIdGrupo(null);
        }
        usuarioRepository.saveAll(usuarios);

        return count;
    }

    @Transactional
    public int resetPosicoesGrupo(Integer idGrupo) {

        Optional<Grupo> grupoOpt = grupoRepository.findById(idGrupo);

        if (grupoOpt.isEmpty()) return 0;

        List<GrupoUsuario> lista = grupoUsuarioRepository.findByGrupo(grupoOpt.get());

        int count = 0;

        for (GrupoUsuario gu : lista) {
            if (gu.getUsuario() != null) {
                gu.setUsuario(null);
                count++;
            }
        }

        grupoUsuarioRepository.saveAll(lista);

        List<Usuario> usuarios = usuarioRepository.findAll();
        for (Usuario u : usuarios) {
            if (idGrupo.equals(u.getIdGrupo())) {
                u.setIdGrupo(null);
            }
        }
        usuarioRepository.saveAll(usuarios);

        return count;
    }


    /**
     * Transfere um aluno de um grupo para outro no sistema, respeitando o limite de vagas.
     * <p>
     * Este método utiliza uma lógica de alocação onde a entidade {@code GrupoUsuario}
     * representa um assento físico (vaga) no grupo. Durante a transferência, a vaga
     * no grupo de origem não é excluída, mas sim esvaziada (definindo o usuário como nulo).
     * Em seguida, o sistema busca a primeira vaga livre no grupo de destino e acomoda o aluno.
     * Isso garante que a capacidade total (posições geradas dinamicamente) de ambos
     * os grupos permaneça intacta.
     * </p>
     *
     * @param moverAlunoForm Objeto (Record) contendo os dados necessários para a transferência:
     * ID do grupo de saída, ID do grupo de destino e o nome do usuário.
     * @throws EntityNotFoundException Se o usuário, grupo de saída, grupo de destino ou a
     * vaga do aluno no grupo de origem não forem encontrados no banco.
     * @throws RuntimeException Se o grupo de destino não possuir vagas disponíveis
     * (todos os registros de {@code GrupoUsuario} daquele grupo já possuírem um usuário).
     */
    @Transactional
    public void moverAluno (MoverAlunoForm moverAlunoForm){
        Usuario usuario = usuarioRepository.findByNome(moverAlunoForm.nomeUsuario())
                .orElseThrow(() -> new EntityNotFoundException("Não foi possivel encontrar esse usuario"));

        Grupo grupoSaida = grupoRepository.findById(moverAlunoForm.idGrupoSaida())
                .orElseThrow(() -> new EntityNotFoundException("Não foi possivel encontrar o grupo de saida"));

        Grupo grupoDestino = grupoRepository.findById(moverAlunoForm.idGrupoDestino())
                .orElseThrow(() -> new EntityNotFoundException("Não foi possivel encontrar o grupo de destino"));


        GrupoUsuario cadeiraOrigem = grupoUsuarioRepository.findByUsuarioAndGrupo(usuario, grupoSaida)
                .orElseThrow(() -> new EntityNotFoundException("Não foi possivel encontrar o grupo desse usuario"));


        cadeiraOrigem.setUsuario(null);
        grupoUsuarioRepository.save(cadeiraOrigem);


        GrupoUsuario cadeiraDestino = grupoUsuarioRepository.findByGrupo(grupoDestino).stream()
                .filter(gu -> gu.getUsuario() == null) // Procura uma vaga livre
                .findFirst()
                .orElseThrow(() -> new RuntimeException("O grupo de destino não tem vagas disponíveis!"));


        cadeiraDestino.setUsuario(usuario);
        grupoUsuarioRepository.save(cadeiraDestino);
    }

    /**
     * Adiciona um novo aluno a um grupo específico ocupando uma vaga (placeholder) pré-alocada.
     * * <p>
     * A arquitetura deste sistema trabalha com pré-alocação de vagas. Isso significa que as
     * entidades {@link GrupoUsuario} correspondentes à capacidade do grupo já são criadas no
     * banco de dados previamente (com o campo {@code usuario} igual a nulo).
     * Este método localiza a primeira "cadeira vazia" (ordenada pela posição), cadastra o novo
     * {@link Usuario} e realiza um update no vínculo para ocupá-la.
     * </p>
     *
     * @param alunoForm DTO contendo o ID do grupo alvo, nome e sobrenome do novo aluno.
     * O objeto deve estar validado (mínimo de caracteres, not null, etc).
     * * @throws EntityNotFoundException se o ID do grupo fornecido não for encontrado no banco.
     * @throws RuntimeException se o grupo já estiver lotado (ou seja, se não existir nenhum
     * {@link GrupoUsuario} com o campo usuário nulo para este grupo).
     * @throws IllegalArgumentException se já existir um usuário cadastrado com o mesmo nome e
     * sobrenome (no formato "nome.sobrenome") dentro do
     * mesmo Trabalho/Atividade.
     */
    public void adicionarNovoAlunoEmUmGrupoEspecifico(@Valid AdicionarNovoAlunoForm alunoForm) {

        Grupo grupo = grupoRepository.findById(alunoForm.idGrupo())
                .orElseThrow(() -> new EntityNotFoundException("Impossível encontrar o grupo"));


        GrupoUsuario vagaDisponivel = grupoUsuarioRepository
                .findFirstByGrupoIdGrupoAndUsuarioIsNullOrderByPosicaoAsc(alunoForm.idGrupo())
                .orElseThrow(() -> new RuntimeException("Este grupo já está lotado!"));

        String nomeFormatado = alunoForm.nome().trim().toLowerCase() + "." +
                alunoForm.sobrenome().trim().toLowerCase();


        if (usuarioRepository.existsByNomeAndTrabalhoIdTrabalho(nomeFormatado, grupo.getTrabalhoEmGrupo().getIdTrabalho())){
            throw new IllegalArgumentException("Já existe um usuário com este nome.");
        }


        Usuario usuario = new Usuario();
        usuario.setNome(nomeFormatado);
        usuario.setTrabalho(grupo.getTrabalhoEmGrupo());
        Usuario usuarioRecemCriado = usuarioRepository.save(usuario);


        vagaDisponivel.setUsuario(usuarioRecemCriado);
        grupoUsuarioRepository.save(vagaDisponivel);
    }
}