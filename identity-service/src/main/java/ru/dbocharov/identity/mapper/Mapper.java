package ru.dbocharov.identity.mapper;

public interface Mapper <F, T>{
    T map(F from);
}
