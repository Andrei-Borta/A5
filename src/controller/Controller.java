package controller;

import exceptions.LanguageInterpreterException;
import model.state.ProgramState;
import model.value.IValue;
import repository.IRepository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class Controller {
    private final IRepository repository;
    private ExecutorService executor;

    public Controller(IRepository repository) {
        this.repository = repository;
    }

    public List<ProgramState> removeCompletedPrograms(List<ProgramState> programStateList) {
        return programStateList.stream()
                .filter(ProgramState::isNotCompleted)
                .collect(Collectors.toList());
    }

    public void oneStepForAll(List<ProgramState> programList) throws Exception {
        programList.forEach(repository::logPrgStateExec);
        programList.forEach(IO::println);

        List<Callable<ProgramState>> callList = programList.stream()
                .map((ProgramState p) -> (Callable<ProgramState>) (p::oneStep))
                .collect(Collectors.toList());

        List<ProgramState> newThreads = executor.invokeAll(callList).stream()
                .map(future -> {
                    try {
                        return future.get();
                    } catch (InterruptedException | ExecutionException e) {
                        throw new LanguageInterpreterException(e.getMessage());
                    }
                })
                .filter(Objects::nonNull)
                .toList();

        programList.addAll(newThreads);
        programList.forEach(repository::logPrgStateExec);
        repository.setProgramsList(programList);
        programList.forEach(IO::println);
    }

    public void allSteps() throws Exception {
        executor = Executors.newFixedThreadPool(2);

        List<ProgramState> programList = removeCompletedPrograms(repository.getProgramsList());
        while(!programList.isEmpty()) {
            Set<Integer> referenced = programList.stream()
                    .flatMap(p -> GarbageCollector.getAddrFromSymTable(
                            p.symbolTable().getAll().values()
                    ).stream())
                    .collect(Collectors.toSet());
            Map<Integer, IValue> newHeap =
                    GarbageCollector.safeGarbageCollector(referenced, programList.getFirst().heap().getAll());
            programList.getFirst().heap().setContent(newHeap);

            oneStepForAll(programList);
            programList = removeCompletedPrograms(repository.getProgramsList());
        }

        executor.shutdownNow();
        repository.setProgramsList(programList);
    }
}
